#!/usr/bin/env python3
"""Statistics and recommendation of a run of an A/B experiment (ISSUE-24 / #53). Standard library only.

Reads the JSON of GET .../runs/{run}/results from stdin (or from --input). The rules are the ones written before the
first run, in docs/ODSOFT/rollout-release/ab-testing.md:
  1 the groups must have the size the split promised (sample ratio mismatch, chi-square): otherwise the run is invalid
  2 each group must have the readers needed to see the smallest difference that matters (MDE) with a power of 80 %
  3 B is chosen only if the 95 % interval of the difference in conversion is above 0, and if the readers who borrow
    any book do not go down. In all the other cases A stays: a change has to prove itself
An A/A test passes when the interval contains 0.

  ab_stats.py [--input results.json] [--mde 0.15] [--json]     |     ab_stats.py --self-test
"""
import argparse
import json
import math
import sys

Z95 = 1.959964      # two-sided, 5 %
Z80 = 0.841621      # power of 80 %
SRM_P = 0.001       # strict: it is a check of the mechanism, repeated in every run


def wilson(successes, total):
    """95 % interval of a proportion. Unlike the normal approximation, it also holds near 0 and 1."""
    if total == 0:
        return 0.0, 1.0
    p, z2 = successes / total, Z95 ** 2
    centre = (p + z2 / (2 * total)) / (1 + z2 / total)
    half = Z95 * math.sqrt(p * (1 - p) / total + z2 / (4 * total ** 2)) / (1 + z2 / total)
    return max(0.0, centre - half), min(1.0, centre + half)


def difference(a, na, b, nb):
    """B - A, with the interval of Newcombe (from the two of Wilson) and the p-value of the z test."""
    if not na or not nb:
        return {"difference": None, "ci95": [-1.0, 1.0], "p_value": None}
    pa, pb = a / na, b / nb
    (la, ua), (lb, ub) = wilson(a, na), wilson(b, nb)
    d = pb - pa
    pooled = (a + b) / (na + nb)
    error = math.sqrt(pooled * (1 - pooled) * (1 / na + 1 / nb))
    return {"difference": d,
            "ci95": [d - math.hypot(pb - lb, ua - pa), d + math.hypot(ub - pb, pa - la)],
            "p_value": math.erfc(abs(d) / error / math.sqrt(2)) if error else 1.0}


def srm_p_value(na, nb):
    """Probability of a split this uneven, or more, if each reader had a 50 % chance."""
    return math.erfc(math.sqrt((na - nb) ** 2 / (na + nb) / 2)) if na + nb else 1.0


def readers_needed(base, mde):
    """Per group, to see an increase of mde over base with a power of 80 % and 5 % of significance."""
    other = min(1.0, base + mde)
    mean = (base + other) / 2
    root = Z95 * math.sqrt(2 * mean * (1 - mean)) + Z80 * math.sqrt(base * (1 - base) + other * (1 - other))
    return math.ceil((root / (other - base)) ** 2) if other > base else None


def analyse(results, mde):
    a, b = (next(v for v in results["variants"] if v["variant"] == name) for name in "AB")
    na, nb = a["readers"], b["readers"]
    out = {"experiment": results["run"]["experiment"], "run": results["run"]["run"],
           "aa_test": results["run"]["aaTest"], "participation": results["run"]["participation"], "mde": mde,
           "variants": {}}
    for name, v in (("A", a), ("B", b)):
        n = v["readers"]
        out["variants"][name] = {**v, "conversion_rate": v["conversions"] / n if n else None,
                                 "conversion_ci95": list(wilson(v["conversions"], n)),
                                 "borrower_rate": v["borrowers"] / n if n else None,
                                 "views_per_reader": v["views"] / n if n else None}
    out["srm_p_value"] = srm_p_value(na, nb)
    out["readers_needed_per_group"] = readers_needed(a["conversions"] / na, mde) if na else None
    out["conversion"] = difference(a["conversions"], na, b["conversions"], nb)
    out["borrowers"] = difference(a["borrowers"], na, b["borrowers"], nb)
    low, high = out["conversion"]["ci95"]
    needed = out["readers_needed_per_group"]
    if out["srm_p_value"] < SRM_P:
        verdict, why = "INVALID", "the groups do not have the expected size: find the cause before reading the rest"
    elif needed is None or min(na, nb) < needed:
        verdict, why = "WAIT", f"each group needs {needed} readers: too early to decide, A stays"
    elif out["aa_test"]:
        verdict, why = (("PASS", "no difference between two equal groups") if low <= 0 <= high else
                        ("FAIL", "two equal groups look different: chance (1 in 20) or a defect"))
    elif low <= 0:
        verdict, why = "A", "B did not prove to be better"
    elif out["borrowers"]["ci95"][1] < 0:
        verdict, why = "A", "B converts more but fewer readers borrow books"
    else:
        verdict, why = "B", "more conversion, and the readers who borrow did not go down"
    out["verdict"], out["reason"] = verdict, why
    return out


def text(r):
    pct = lambda x: "-" if x is None else f"{100 * x:.1f} %"
    pp = lambda d: ("-" if d["difference"] is None else
                    f"{100 * d['difference']:+.1f} pp, 95 % CI [{100 * d['ci95'][0]:+.1f}, {100 * d['ci95'][1]:+.1f}], "
                    f"p = {d['p_value']:.4f}")
    lines = [f"{r['experiment']} run {r['run']}{' (A/A test)' if r['aa_test'] else ''}, "
             f"{r['participation']} % of the eligible readers",
             f"{'':3}{'readers':>8}{'views':>7}{'converted':>11}{'rate':>9}{'95 % CI':>20}{'borrowed any':>14}"]
    for name, v in r["variants"].items():
        ci = f"[{100 * v['conversion_ci95'][0]:.1f}, {100 * v['conversion_ci95'][1]:.1f}]"
        lines.append(f"{name:3}{v['readers']:>8}{v['views']:>7}{v['conversions']:>11}{pct(v['conversion_rate']):>9}"
                     f"{ci:>20}{pct(v['borrower_rate']):>14}")
    lines += [f"conversion, B - A:   {pp(r['conversion'])}",
              f"borrowed any, B - A: {pp(r['borrowers'])}",
              f"split: p = {r['srm_p_value']:.3f} · readers needed per group to see {100 * r['mde']:.0f} pp: "
              f"{r['readers_needed_per_group']}",
              f"=> {r['verdict']}: {r['reason']}"]
    return "\n".join(lines)


def self_test():
    """Against published values: Newcombe (1998), table II, example 56/70 and 48/80; Fleiss for the sample size."""
    low, high = difference(48, 80, 56, 70)["ci95"]
    assert abs(low - 0.0524) < 5e-4 and abs(high - 0.3339) < 5e-4, (low, high)
    low, high = wilson(81, 263)
    assert abs(low - 0.2553) < 5e-4 and abs(high - 0.3662) < 5e-4, (low, high)
    assert abs(srm_p_value(550, 450) - 0.00157) < 5e-5
    assert readers_needed(0.30, 0.15) == 163, readers_needed(0.30, 0.15)

    def verdict(na, ca, nb, cb, aa=False, ba=None, bb=None):
        v = lambda name, n, c, b: {"variant": name, "readers": n, "views": n, "conversions": c,
                                   "borrowers": c if b is None else b, "lendings": c}
        return analyse({"run": {"experiment": "x", "run": 1, "aaTest": aa, "participation": 100},
                        "variants": [v("A", na, ca, ba), v("B", nb, cb, bb)]}, 0.15)["verdict"]
    assert verdict(200, 60, 200, 92) == "B"
    assert verdict(200, 60, 200, 64) == "A"
    assert verdict(200, 60, 200, 92, ba=180, bb=120) == "A"
    assert verdict(50, 5, 50, 30) == "WAIT"
    assert verdict(400, 120, 200, 92) == "INVALID"
    assert verdict(200, 60, 200, 64, aa=True) == "PASS"
    assert verdict(200, 60, 200, 92, aa=True) == "FAIL"
    assert verdict(0, 0, 0, 0) == "WAIT"
    print("ok")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--input")
    parser.add_argument("--mde", type=float, default=0.15)
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        sys.exit()
    with (open(args.input, encoding="utf-8") if args.input else sys.stdin) as source:
        report = analyse(json.load(source), args.mde)
    print(json.dumps(report, indent=2) if args.json else text(report))
