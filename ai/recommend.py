# -*- coding: utf-8 -*-
"""
智能推荐示例：给定日期，预测每个实验室各时段的「被预约概率」，
按概率从低到高给出最可能空闲的时段（供学生预约参考）。
用法：python recommend.py 2026-12-18
"""
import datetime as dt
import json
import os
import platform
import sys

import numpy as np
import pandas as pd

BASE = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(BASE, "data", "lab_slots.csv")
OUT = os.path.join(BASE, "output")

df = pd.read_csv(DATA)
meta = json.load(open(os.path.join(OUT, "metrics.json"), encoding="utf-8"))
npz = np.load(os.path.join(OUT, "models.npz"))
w, b = npz["lr_w"], npz["lr_b"]
mu, sd = npz["lr_mu"], npz["lr_sd"]
FEATS = meta["features"]

target = sys.argv[1] if len(sys.argv) > 1 else "2026-12-18"
day = dt.date.fromisoformat(target)
weekday = day.weekday()
week_no = (day - dt.date(2026, 9, 7)).days // 7 + 1
is_weekend = int(weekday >= 5)
is_exam = int(week_no in (10, 11, 12))

labs = (df[["lab_id", "lab_name", "capacity", "lab_status"]]
        .drop_duplicates().sort_values("lab_id"))
slots = (df[["lab_id", "hour", "slot_name"]]).drop_duplicates()

rows = []
for _, lab in labs.iterrows():
    prev7 = int(df[df["lab_id"] == lab["lab_id"]]["prev7_lab_bookings"].median())
    for _, s in slots[slots["lab_id"] == lab["lab_id"]].iterrows():
        r = {
            "week_no": week_no, "capacity": lab["capacity"],
            "prev7_lab_bookings": prev7, "is_exam_week": is_exam,
            "is_weekend": is_weekend,
            "lab_id": lab["lab_id"], "hour": s["hour"],
            "weekday": weekday, "slot_name": s["slot_name"],
            "lab_name": lab["lab_name"], "lab_status": lab["lab_status"],
        }
        rows.append(r)
cand = pd.DataFrame(rows)

# 业务规则：维修中的实验室不参与推荐
cand = cand[cand["lab_status"] != "MAINTENANCE"].reset_index(drop=True)

feat = pd.DataFrame()
feat["week_no"] = cand["week_no"]
feat["capacity"] = cand["capacity"]
feat["prev7_lab_bookings"] = cand["prev7_lab_bookings"]
feat["is_exam_week"] = cand["is_exam_week"]
feat["is_weekend"] = cand["is_weekend"]
for lab in sorted(df["lab_id"].unique()):
    feat[f"lab_{lab}"] = (cand["lab_id"] == lab).astype(int)
for h in sorted(df["hour"].unique()):
    feat[f"hour_{h}"] = (cand["hour"] == h).astype(int)
for d in range(7):
    feat[f"weekday_{d}"] = (cand["weekday"] == d).astype(int)
X = feat[FEATS].values.astype(float)
X = (X - mu) / sd
p = 1 / (1 + np.exp(-(X @ w + b)))
cand["book_prob"] = p
cand = cand.sort_values("book_prob").reset_index(drop=True)

print("=" * 66)
print("运行环境:", platform.platform(), "| Python", platform.python_version())
print("运行时间:", dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S"))
print("目标日期:", target, "| 星期", "一二三四五六日"[weekday], "| 第 %d 教学周" % week_no)
print("=" * 66)
print("\n所有实验室时段的「被预约概率」（越低越可能空闲）:")
show = cand[["lab_name", "slot_name", "book_prob"]].copy()
show["book_prob"] = show["book_prob"].map(lambda v: "%.3f" % v)
print(show.to_string(index=False))

top = cand.head(5)
print("\n推荐 TOP5（最可能空闲的时段）:")
for i, (_, r) in enumerate(top.iterrows(), 1):
    print("  %d. %s  %s  预计被约概率 %.1f%%" %
          (i, r["lab_name"], r["slot_name"], r["book_prob"] * 100))
print("\n说明：概率低于 50% 视为「较可能可约」，仅供预约时参考，最终以教师审核为准。")
print("完成时间: %s | 主机: %s" % (dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
                                   os.environ.get("COMPUTERNAME", "?")))
