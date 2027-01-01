from scripts.release_tag import next_tag


version = "48.4.2"
base = "v48.4.2-fixed."
tags = [base + s for s in ("1", "2", "3-beta.1", "3-beta.2")]
assert next_tag(version, True, tags) == (base + "3-beta.3", 3)
assert next_tag(version, False, tags) == (base + "3", 3)
assert next_tag(version, True, tags + [base + "3"]) == (base + "4-beta.1", 4)
assert next_tag(version, True, [base + "10-beta.8"]) == (base + "10-beta.9", 10)
assert next_tag(version, False, [base + "10", base + "10-extra"]) == (base + "11", 11)
assert next_tag("48.5.1", False, tags) == ("v48.5.1-fixed.1", 1)
print("Release tag tests passed")
