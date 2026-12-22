"""Explicit base-policy -> same-map runtime currency boundary for offline quotes.

Never scale the exported item or component values: ProjectE already mapped
them at runtime. Compare measured coin and penny to reviewed base anchors
times the caller's expected denomination, fail closed on stale/mixed maps.
"""
def runtime_currency_policy(policy, values, expected_multiplier):
    if type(expected_multiplier) is not int or not 1 <= expected_multiplier <= 2147483647:
        raise ValueError("Expected a positive native integer denomination multiplier")
    out = dict(policy)
    for key, item in (("coin_emc", "tmm:coin"), ("penny_emc", "tmm:penny")):
        base = policy[key]
        if type(base) is not int or base <= 0:
            raise ValueError("Invalid base currency anchor: " + item)
        runtime = values.get(item)
        if type(runtime) is not int or runtime != base * expected_multiplier:
            raise ValueError("Mapped currency anchor differs from expected denomination: " + item)
        out[key] = runtime
    if out["coin_emc"] % out["penny_emc"]:
        raise ValueError("Nonintegral mapped coin/penny exchange")
    return out
