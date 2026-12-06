extends SceneTree
## Standalone Godot CLI validator for all 1,000 levels in res://resources/levels/levels.json.
## Run: godot --headless --path /mnt/d/color_flow --script res://tools/level_validator/validate_levels.gd

func _init() -> void:
	var tester = load("res://tests/level_validation/test_all_levels.gd").new()
	var failures: Array[String] = tester.run_all()
	if failures.is_empty():
		print("VALIDATION PASSED: All 1,000 levels verified in Godot!")
		quit(0)
	else:
		for f in failures:
			push_error(f)
		print("VALIDATION FAILED: %d errors" % failures.size())
		quit(1)
