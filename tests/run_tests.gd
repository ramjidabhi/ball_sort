extends SceneTree
## Headless test runner for Color Flow.
## Usage: godot --headless --path /mnt/d/color_flow --script res://tests/run_tests.gd

func _init() -> void:
	print("=== Color Flow Automated Test Suite ===")
	var all_failures: Array[String] = []

	var engine_tests := TestPuzzleEngine.new()
	var f1 := engine_tests.run_all()
	print("[TestPuzzleEngine] failures: %d" % f1.size())
	all_failures.append_array(f1)

	var args := OS.get_cmdline_user_args()
	if "--with-levels" in args:
		var lvl_script := load("res://tests/level_validation/test_all_levels.gd")
		if lvl_script != null:
			var lvl_test = lvl_script.new()
			var f2: Array[String] = lvl_test.run_all()
			print("[TestAllLevels] failures: %d" % f2.size())
			all_failures.append_array(f2)

	if "--with-integration" in args:
		var int_script := load("res://tests/integration/test_systems_integration.gd")
		if int_script != null:
			var int_test = int_script.new()
			var f3: Array[String] = int_test.run_all()
			print("[TestSystemsIntegration] failures: %d" % f3.size())
			all_failures.append_array(f3)

	if all_failures.is_empty():
		print("ALL TESTS PASSED!")
		quit(0)
	else:
		for err in all_failures:
			push_error("TEST FAILURE: " + err)
		print("FAILED (%d errors)" % all_failures.size())
		quit(1)
