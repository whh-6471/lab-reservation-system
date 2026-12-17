# -*- coding: utf-8 -*-
"""
实验室时段需求预测 —— 训练、调参与评估脚本
--------------------------------------------------
用纯 numpy 手写三种模型，便于课程展示：
  1) 逻辑回归 (梯度下降 + L2)
  2) 决策树 (基尼系数，最大深度可调)
  3) K 近邻 (k 可调)
流程：读数据 -> 特征工程 -> 划分训练/测试 -> 5 折交叉验证调参 ->
      测试集评估 -> 画图 -> 保存模型与指标
输出：output/*.png, output/metrics.json
"""
import json
import os
import platform
import sys
import time
import datetime
import numpy as np
import pandas as pd
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False

BASE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(BASE, "data", "lab_slots.csv")
OUT = os.path.join(BASE, "output")
os.makedirs(OUT, exist_ok=True)
T0 = time.time()
rng = np.random.default_rng(7)

# ---------------------------------------------------------------- 特征工程
df = pd.read_csv(DATA)

feat = pd.DataFrame()
feat["week_no"] = df["week_no"]
feat["capacity"] = df["capacity"]
feat["prev7_lab_bookings"] = df["prev7_lab_bookings"]
feat["is_exam_week"] = df["is_exam_week"]
feat["is_weekend"] = df["is_weekend"]
for lab in sorted(df["lab_id"].unique()):
    feat[f"lab_{lab}"] = (df["lab_id"] == lab).astype(int)
for h in sorted(df["hour"].unique()):
    feat[f"hour_{h}"] = (df["hour"] == h).astype(int)
for d in range(7):
    feat[f"weekday_{d}"] = (df["weekday"] == d).astype(int)

X = feat.values.astype(float)
y = df["booked"].values.astype(int)
names = list(feat.columns)

# 分层划分 80% / 20%
pos = np.where(y == 1)[0]
neg = np.where(y == 0)[0]
rng.shuffle(pos)
rng.shuffle(neg)
n_pos_test = int(len(pos) * 0.2)
n_neg_test = int(len(neg) * 0.2)
test_idx = np.concatenate([pos[:n_pos_test], neg[:n_neg_test]])
train_idx = np.concatenate([pos[n_pos_test:], neg[n_neg_test:]])
rng.shuffle(train_idx)
Xtr, Xte = X[train_idx], X[test_idx]
ytr, yte = y[train_idx], y[test_idx]


def standardize(a, b):
    mu, sd = a.mean(0), a.std(0)
    sd[sd == 0] = 1.0
    return (a - mu) / sd, (b - mu) / sd


def metrics(yt, yp):
    tp = int(((yt == 1) & (yp == 1)).sum())
    fp = int(((yt == 0) & (yp == 1)).sum())
    fn = int(((yt == 1) & (yp == 0)).sum())
    tn = int(((yt == 0) & (yp == 0)).sum())
    acc = (tp + tn) / max(1, len(yt))
    prec = tp / max(1, tp + fp)
    rec = tp / max(1, tp + fn)
    f1 = 2 * prec * rec / max(1e-9, prec + rec)
    return {"accuracy": round(acc, 4), "precision": round(prec, 4),
            "recall": round(rec, 4), "f1": round(f1, 4),
            "confusion": [[tn, fp], [fn, tp]]}


def auc_score(yt, score):
    order = np.argsort(score)
    ranks = np.empty(len(score), dtype=float)
    ranks[order] = np.arange(1, len(score) + 1)
    n1 = int((yt == 1).sum())
    n0 = int((yt == 0).sum())
    return (ranks[yt == 1].sum() - n1 * (n1 + 1) / 2) / max(1, n1 * n0)


# ---------------------------------------------------------------- 模型实现
class LogisticRegressionGD:
    def __init__(self, lr=0.1, epochs=400, l2=0.01):
        self.lr, self.epochs, self.l2 = lr, epochs, l2

    def fit(self, X, y):
        n, d = X.shape
        self.w = np.zeros(d)
        self.b = 0.0
        self.loss_hist = []
        for _ in range(self.epochs):
            z = X @ self.w + self.b
            p = 1 / (1 + np.exp(-z))
            loss = -np.mean(y * np.log(p + 1e-9) + (1 - y) * np.log(1 - p + 1e-9)) \
                   + self.l2 * np.sum(self.w ** 2) / n
            self.loss_hist.append(float(loss))
            grad_w = X.T @ (p - y) / n + 2 * self.l2 * self.w / n
            grad_b = np.mean(p - y)
            self.w -= self.lr * grad_w
            self.b -= self.lr * grad_b
        return self

    def predict_proba(self, X):
        return 1 / (1 + np.exp(-(X @ self.w + self.b)))

    def predict(self, X):
        return (self.predict_proba(X) >= 0.5).astype(int)


class DecisionTree:
    def __init__(self, max_depth=4, min_samples_leaf=5):
        self.max_depth, self.min_samples_leaf = max_depth, min_samples_leaf

    @staticmethod
    def _gini(y):
        p = y.mean()
        return 2 * p * (1 - p)

    def fit(self, X, y):
        self.n_features_ = X.shape[1]
        self.importance_ = np.zeros(self.n_features_)
        self.tree_ = self._build(X, y, 0)
        return self

    def _build(self, X, y, depth):
        if (depth >= self.max_depth or len(y) <= self.min_samples_leaf
                or len(np.unique(y)) == 1):
            return {"leaf": int(y.mean() >= 0.5), "n": len(y)}
        best = None
        for f in range(X.shape[1]):
            vals = np.unique(X[:, f])
            if len(vals) <= 1:
                continue
            cands = vals if len(vals) <= 2 else np.unique(np.quantile(X[:, f], np.linspace(0.05, 0.95, 16)))
            for t in cands:
                left = X[:, f] <= t
                nl, nr = left.sum(), len(y) - left.sum()
                if nl < self.min_samples_leaf or nr < self.min_samples_leaf:
                    continue
                imp = (nl * self._gini(y[left]) + nr * self._gini(y[~left])) / len(y)
                if best is None or imp < best[0]:
                    best = (imp, f, float(t), left)
        if best is None:
            return {"leaf": int(y.mean() >= 0.5), "n": len(y)}
        imp, f, t, left = best
        self.importance_[f] += (len(y) * self._gini(y) - (left.sum() * self._gini(y[left]) + (~left).sum() * self._gini(y[~left])))
        return {"feature": f, "thr": t, "n": len(y),
                "left": self._build(X[left], y[left], depth + 1),
                "right": self._build(X[~left], y[~left], depth + 1)}

    @staticmethod
    def _one(node, x):
        while "leaf" not in node:
            node = node["left"] if x[node["feature"]] <= node["thr"] else node["right"]
        return node["leaf"]

    def predict(self, X):
        return np.array([self._one(self.tree_, x) for x in X])


class KNN:
    def __init__(self, k=5):
        self.k = k

    def fit(self, X, y):
        self.X, self.y = X, y
        return self

    def predict_proba(self, X):
        out = []
        for x in X:
            d = np.sqrt(((self.X - x) ** 2).sum(1))
            idx = np.argsort(d)[:self.k]
            out.append(float(self.y[idx].mean()))
        return np.array(out)

    def predict(self, X):
        return (self.predict_proba(X) >= 0.5).astype(int)


def cv_score(make_model, X, y, k=5, scale=False, seed=11):
    r = np.random.default_rng(seed)
    idx = np.arange(len(y))
    r.shuffle(idx)
    folds = np.array_split(idx, k)
    f1s = []
    for i in range(k):
        te = folds[i]
        tr = np.concatenate([folds[j] for j in range(k) if j != i])
        a, b = X[tr], X[te]
        if scale:
            a, b = standardize(a, b)
        m = make_model().fit(a, y[tr])
        pred = m.predict(b)
        f1s.append(metrics(y[te], pred)["f1"])
    return float(np.mean(f1s))


# ---------------------------------------------------------------- 调参
print("=" * 62)
print("运行环境:", platform.platform(), "| Python", platform.python_version())
print("运行时间:", datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"))
print("数据:", DATA.split(os.sep)[-1], "| 样本", len(df), "| 正样本率 %.3f" % y.mean())
print("训练集 %d 条，测试集 %d 条，特征 %d 维" % (len(train_idx), len(test_idx), len(names)))
print("=" * 62)

lr_grid = [0.01, 0.05, 0.1, 0.3, 0.5]
lr_cv = []
print("\n[1] 逻辑回归学习率调参 (5 折交叉验证 F1)")
for lr in lr_grid:
    s = cv_score(lambda: LogisticRegressionGD(lr=lr, epochs=400), Xtr, ytr, scale=True)
    lr_cv.append({"lr": lr, "cv_f1": round(s, 4)})
    print("  lr=%-5s  CV F1=%.4f" % (lr, s))

dt_grid = [2, 3, 4, 5, 6, 8]
dt_cv = []
print("\n[2] 决策树最大深度调参 (5 折交叉验证 F1)")
for d in dt_grid:
    s = cv_score(lambda: DecisionTree(max_depth=d), Xtr, ytr)
    dt_cv.append({"max_depth": d, "cv_f1": round(s, 4)})
    print("  max_depth=%-3d CV F1=%.4f" % (d, s))

knn_grid = [3, 5, 7, 11]
knn_cv = []
print("\n[3] KNN 的 k 调参 (5 折交叉验证 F1)")
for k in knn_grid:
    s = cv_score(lambda: KNN(k=k), Xtr, ytr, scale=True)
    knn_cv.append({"k": k, "cv_f1": round(s, 4)})
    print("  k=%-3d CV F1=%.4f" % (k, s))

best_lr = max(lr_cv, key=lambda x: x["cv_f1"])["lr"]
best_d = max(dt_cv, key=lambda x: x["cv_f1"])["max_depth"]
best_k = max(knn_cv, key=lambda x: x["cv_f1"])["k"]
print("\n最优: 逻辑回归 lr=%s | 决策树 max_depth=%s | KNN k=%s" % (best_lr, best_d, best_k))

# ---------------------------------------------------------------- 测试集评估
Xtr_s, Xte_s = standardize(Xtr, Xte)

lr_model = LogisticRegressionGD(lr=best_lr, epochs=400).fit(Xtr_s, ytr)
dt_model = DecisionTree(max_depth=best_d).fit(Xtr, ytr)
knn_model = KNN(k=best_k).fit(Xtr_s, ytr)

results = {}
preds = {}
for name, model, X_, y_ in [("逻辑回归", lr_model, Xte_s, yte),
                             ("决策树", dt_model, Xte, yte),
                             ("KNN", knn_model, Xte_s, yte)]:
    yp = model.predict(X_)
    preds[name] = yp
    m = metrics(y_, yp)
    if name != "决策树":
        m["auc"] = round(auc_score(y_, model.predict_proba(X_)), 4)
    results[name] = m
    print("\n[测试集] %s: acc=%.4f precision=%.4f recall=%.4f f1=%.4f %s" %
          (name, m["accuracy"], m["precision"], m["recall"], m["f1"],
           ("auc=%.4f" % m["auc"]) if "auc" in m else ""))

# ---------------------------------------------------------------- 图表
# 图1 各时段预约率
rate = df.groupby("slot_name")["booked"].mean().sort_index()
plt.figure(figsize=(7, 4))
plt.bar(rate.index, rate.values, color="#2E86DE")
plt.title("各时段预约率")
plt.xlabel("时间段")
plt.ylabel("预约率")
plt.ylim(0, 1)
for i, v in enumerate(rate.values):
    plt.text(i, v + 0.02, "%.2f" % v, ha="center")
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig1_hour_rate.png"), dpi=150)
plt.close()

# 图2 逻辑回归损失曲线
plt.figure(figsize=(7, 4))
plt.plot(lr_model.loss_hist, color="#EE5253")
plt.title("逻辑回归训练损失曲线 (lr=%s)" % best_lr)
plt.xlabel("迭代轮数")
plt.ylabel("交叉熵损失")
plt.grid(alpha=0.3)
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig2_lr_loss.png"), dpi=150)
plt.close()

# 图3 三模型指标对比
labels = ["accuracy", "precision", "recall", "f1"]
cn = ["准确率", "精确率", "召回率", "F1"]
x = np.arange(len(labels))
w = 0.25
plt.figure(figsize=(8, 4.5))
for i, (name, m) in enumerate(results.items()):
    plt.bar(x + (i - 1) * w, [m[k] for k in labels], width=w, label=name)
plt.xticks(x, cn)
plt.ylim(0, 1)
plt.title("三种模型在测试集上的指标对比")
plt.legend()
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig3_compare.png"), dpi=150)
plt.close()

# 图4 最佳模型混淆矩阵
best_name = max(results, key=lambda k: results[k]["f1"])
cm = results[best_name]["confusion"]
plt.figure(figsize=(5, 4))
plt.imshow(cm, cmap="Blues")
for i in range(2):
    for j in range(2):
        plt.text(j, i, cm[i][j], ha="center", va="center",
                 color="white" if cm[i][j] > np.max(cm) / 2 else "black", fontsize=14)
plt.xticks([0, 1], ["未预约", "已预约"])
plt.yticks([0, 1], ["未预约", "已预约"])
plt.title("混淆矩阵：%s (F1=%.3f)" % (best_name, results[best_name]["f1"]))
plt.xlabel("预测")
plt.ylabel("真实")
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig4_confusion.png"), dpi=150)
plt.close()

# 图5 调参曲线
plt.figure(figsize=(7, 4))
plt.plot([e["max_depth"] for e in dt_cv], [e["cv_f1"] for e in dt_cv], marker="o")
plt.title("决策树最大深度与交叉验证 F1")
plt.xlabel("max_depth")
plt.ylabel("CV F1")
plt.grid(alpha=0.3)
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig5_dt_depth.png"), dpi=150)
plt.close()

# 图6 决策树特征重要性 Top10
imp = dt_model.importance_
order = np.argsort(imp)[::-1][:10]
plt.figure(figsize=(7, 4.5))
plt.barh([names[i] for i in order][::-1], [imp[i] for i in order][::-1], color="#10AC84")
plt.title("决策树特征重要性 Top10")
plt.tight_layout()
plt.savefig(os.path.join(OUT, "fig6_importance.png"), dpi=150)
plt.close()

# ---------------------------------------------------------------- 保存
np.savez(os.path.join(OUT, "models.npz"),
         lr_w=lr_model.w, lr_b=lr_model.b,
         lr_mu=Xtr.mean(0), lr_sd=np.where(Xtr.std(0) == 0, 1.0, Xtr.std(0)))

meta = {
    "generated_at": datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
    "env": platform.platform(),
    "python": platform.python_version(),
    "samples": int(len(df)),
    "positive_rate": round(float(y.mean()), 4),
    "train_size": int(len(train_idx)),
    "test_size": int(len(test_idx)),
    "features": names,
    "feature_importance_top": {names[i]: round(float(imp[i]), 4) for i in order},
    "tuning": {"lr": lr_cv, "dt_depth": dt_cv, "knn_k": knn_cv},
    "best_params": {"lr": best_lr, "dt_max_depth": best_d, "knn_k": best_k},
    "test_metrics": results,
    "best_model": best_name,
}
with open(os.path.join(OUT, "metrics.json"), "w", encoding="utf-8") as f:
    json.dump(meta, f, ensure_ascii=False, indent=2)

print("\n最佳模型: %s" % best_name)
print("数据: %d 样本 | 正样本率 %.3f | 训练 %d | 测试 %d | 特征 %d 维"
      % (len(df), y.mean(), len(train_idx), len(test_idx), len(names)))
print("图表与指标已保存到:", OUT)
print("完成时间: %s | 主机: %s | 用时 %.1f 秒"
      % (datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
         os.environ.get("COMPUTERNAME", "?"), time.time() - T0))
