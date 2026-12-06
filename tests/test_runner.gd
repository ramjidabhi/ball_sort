extends Node
## Full-tree headless test runner with all project autoloads active.
## Usage: godot --headless --path /mnt/d/color_flow res://tests/test_runner.tscn [-- --with-levels]

func _ready() -> void:
	print("=== Color Flow Automated Test Suite ===")
	var all_failures: Array[String] = []

	var engine_tests := TestPuzzleEngine.new()
	var f1 := engine_tests.run_all()
	print("[TestPuzzleEngine] failures: %d" % f1.size())
	all_failures.append_array(f1)

	var int_script := load("res://tests/integration/test_systems_integration.gd")
	var int_test = int_script.new()
	var f2: Array[String] = int_test.run_all()
	print("[TestSystemsIntegration] failures: %d" % f2.size())
	all_failures.append_array(f2)

	var args := OS.get_cmdline_user_args()
	if "--with-levels" in args:
		var lvl_script := load("res://tests/level_validation/test_all_levels.gd")
		var lvl_test = lvl_script.new()
		var f3: Array[String] = lvl_test.run_all()
		print("[TestAllLevels] failures: %d" % f3.size())
		all_failures.append_array(f3)

	if "--with-bench" in args:
		var bench_script := load("res://tests/integration/test_performance_benchmark.gd")
		var bench_test = bench_script.new()
		var f4: Array[String] = bench_test.run_all()
		print("[TestPerformanceBenchmark] failures: %d" % f4.size())
		all_failures.append_array(f4)

	if all_failures.is_empty():
		print("ALL TESTS PASSED!")
		get_tree().quit(0)
	else:
		for err in all_failures:
			push_error("TEST FAILURE: " + err)
		print("FAILED (%d errors)" % all_failures.size())
		get_tree().quit(1)
