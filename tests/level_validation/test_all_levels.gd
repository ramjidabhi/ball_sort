class_name TestAllLevels
extends RefCounted
## Verifies all 1,000 levels in res://resources/levels/levels.json for schema, uniqueness, and solvability.

const LEVELS_PATH := "res://resources/levels/levels.json"


func run_all() -> Array[String]:
	var failures: Array[String] = []
	if not FileAccess.file_exists(LEVELS_PATH):
		failures.append("Missing levels.json at %s" % LEVELS_PATH)
		return failures

	var text := FileAccess.get_file_as_string(LEVELS_PATH)
	var parsed = JSON.parse_string(text)
	if not (parsed is Dictionary) or not parsed.has("levels"):
		failures.append("Invalid JSON structure in levels.json")
		return failures

	var levels: Array = parsed["levels"]
	if levels.size() != 1000:
		failures.append("Expected exactly 1000 levels, found %d" % levels.size())
		return failures

	var seen_keys: Dictionary = {}
	var expected_tiers := {
		"beginner": [1, 100],
		"easy": [101, 250],
		"normal": [251, 450],
		"medium": [451, 650],
		"hard": [651, 800],
		"expert": [801, 950],
		"master": [951, 1000],
	}

	for i in range(levels.size()):
		var lvl: Dictionary = levels[i]
		var expected_id := i + 1
		var actual_id := int(lvl.get("id", -1))
		if actual_id != expected_id:
			failures.append("Level index %d has id %d (expected %d)" % [i, actual_id, expected_id])
			continue

		var diff := str(lvl.get("difficulty", ""))
		if not expected_tiers.has(diff):
			failures.append("Level %d has unknown difficulty '%s'" % [actual_id, diff])
		else:
			var bounds: Array = expected_tiers[diff]
			if actual_id < bounds[0] or actual_id > bounds[1]:
				failures.append("Level %d difficulty '%s' out of range %s" % [actual_id, diff, str(bounds)])

		if not bool(lvl.get("validated", false)):
			failures.append("Level %d is not marked validated" % actual_id)

		var state := PuzzleState.from_config(lvl.get("config", []), int(lvl.get("capacity", 4)))
		var ckey := state.canonical_key()
		if seen_keys.has(ckey):
			failures.append("Level %d duplicates level %d" % [actual_id, seen_keys[ckey]])
		else:
			seen_keys[ckey] = actual_id

		var res := LevelValidator.validate_level(lvl, true, 30000)
		if not res["valid"]:
			failures.append("Level %d failed validation: %s" % [actual_id, ", ".join(res["errors"])])

		if actual_id % 250 == 0:
			print("[TestAllLevels] Verified %d / 1000 levels..." % actual_id)

	return failures
