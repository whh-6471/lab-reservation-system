# -*- coding: utf-8 -*-
"""
实验室时段需求数据集生成脚本
--------------------------------------------------
说明：
  系统当前只有 9 条真实预约记录，不足以训练模型。本脚本按实验室的开放时间、
  容量、状态（来自 lab_info 表）以及课程作息规律，用规则 + 概率模型模拟
  一个学期 12 周的「时段是否被预约」样本，作为模型的训练/评估数据。

输出：data/lab_slots.csv
字段：
  date, week_no, weekday, is_weekend, lab_id, lab_name, capacity,
  hour, slot_name, lab_status, prev7_lab_bookings, is_exam_week, booked
"""
import datetime as dt
import numpy as np
import pandas as pd

rng = np.random.default_rng(42)

# 与 lab_info 表保持一致：编号、容量、开放时段、状态
LABS = [
    {"id": 1, "code": "LAB-A201", "name": "计算机实验室 A201", "capacity": 40, "open_start": 8,  "open_end": 20, "status": "AVAILABLE",   "pop": 1.2},
    {"id": 2, "code": "LAB-B105", "name": "电子电路实验室 B105", "capacity": 30, "open_start": 8,  "open_end": 18, "status": "AVAILABLE",   "pop": 0.6},
    {"id": 5, "code": "LAB-E102", "name": "机械工程实训室 E102", "capacity": 36, "open_start": 8,  "open_end": 19, "status": "MAINTENANCE", "pop": -0.8},
    {"id": 3, "code": "LAB-C302", "name": "化学分析实验室 C302", "capacity": 24, "open_start": 8,  "open_end": 17, "status": "AVAILABLE",   "pop": 0.0},
    {"id": 4, "code": "LAB-D401", "name": "生物医学实验室 D401", "capacity": 20, "open_start": 9,  "open_end": 17, "status": "AVAILABLE",   "pop": -0.3},
]

# 2 小时一个时段（系统限制单次最长 4 小时，2 小时是课程实验的常见长度）
SLOT_HOURS = [8, 10, 12, 16, 18]
SLOT_NAME = {8: "08-10", 10: "10-12", 12: "12-14", 16: "16-18", 18: "18-20"}

# 各时段的真实需求倾向（12-14 午休低，16-18 最高）
HOUR_EFFECT = {8: 0.1, 10: 0.55, 12: -0.5, 16: 0.8, 18: 0.2}

WEEK_START = dt.date(2026, 9, 7)   # 第 1 周周一
N_WEEKS = 12
EXAM_WEEKS = {10, 11, 12}          # 学期末两周多的实验集中期，需求偏高

rows = []
for w in range(1, N_WEEKS + 1):
    for d in range(7):
        day = WEEK_START + dt.timedelta(days=(w - 1) * 7 + d)
        weekday = day.weekday()               # 0=周一
        is_weekend = 1 if weekday >= 5 else 0

        for lab in LABS:
            for hour in SLOT_HOURS:
                # 时段必须完全落在实验室开放时间内
                if hour < lab["open_start"] or hour + 2 > lab["open_end"]:
                    continue

                # 需求概率：logit = 线性组合 + 随机扰动
                logit = (
                    -0.4
                    + lab["pop"]
                    + HOUR_EFFECT[hour]
                    - 0.9 * is_weekend
                    + 0.35 * (0 if weekday in (2, 4) else -1)   # 周三/周五略低
                    + 0.5 * (1 if w in EXAM_WEEKS else 0)
                    + 0.01 * w
                    + 0.15 * (lab["capacity"] / 40.0)
                    - 1.2 * (1 if lab["status"] == "MAINTENANCE" else 0)
                )
                p = 1.0 / (1.0 + np.exp(-logit))
                booked = int(rng.random() < p)

                rows.append({
                    "date": day.isoformat(),
                    "week_no": w,
                    "weekday": weekday,
                    "is_weekend": is_weekend,
                    "lab_id": lab["id"],
                    "lab_name": lab["name"],
                    "capacity": lab["capacity"],
                    "hour": hour,
                    "slot_name": SLOT_NAME[hour],
                    "lab_status": lab["status"],
                    "is_exam_week": 1 if w in EXAM_WEEKS else 0,
                    "booked": booked,
                })

df = pd.DataFrame(rows)

# 历史特征：该实验室最近 7 天的预约次数（按日期滚动，避免使用未来信息）
df = df.sort_values(["date", "lab_id", "hour"]).reset_index(drop=True)
df["date_dt"] = pd.to_datetime(df["date"])
prev7 = []
for idx, r in df.iterrows():
    mask = (df["lab_id"] == r["lab_id"]) & (df["date_dt"] >= r["date_dt"] - pd.Timedelta(days=7)) & (df["date_dt"] < r["date_dt"])
    prev7.append(int(df.loc[mask, "booked"].sum()))
df["prev7_lab_bookings"] = prev7
df = df.drop(columns=["date_dt"])

import os
os.makedirs(os.path.join(os.path.dirname(os.path.abspath(__file__)), "data"), exist_ok=True)
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "data", "lab_slots.csv")
df.to_csv(out, index=False, encoding="utf-8-sig")

print("样本数:", len(df))
print("正样本(被预约)比例: %.3f" % df["booked"].mean())
print("写入:", out)
print(df.head(5).to_string())
