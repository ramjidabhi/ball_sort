extends Node
## Loads and caches the 1,000 validated levels from res://resources/levels/levels.json.

const LEVELS_JSON_PATH := "res://resources/levels/levels.json"

var _levels_by_id: Dictionary = {}
var _loaded: bool = false


func _ready() -> void:
	load_levels()


## Loads all levels into memory for O(1) lookup.
func load_levels() -> bool:
	if _loaded and not _levels_by_id.is_empty():
		return true
	if not FileAccess.file_exists(LEVELS_JSON_PATH):
		push_warning("LevelManager: Levels file not found at %s" % LEVELS_JSON_PATH)
		return false

	var text := FileAccess.get_file_as_string(LEVELS_JSON_PATH)
	var parsed = JSON.parse_string(text)
	if not (parsed is Dictionary) or not parsed.has("levels"):
		push_error("LevelManager: Invalid levels.json format")
		return false

	_levels_by_id.clear()
	var list: Array = parsed["levels"]
	for item in list:
		if item is Dictionary and item.has("id"):
			_levels_by_id[int(item["id"])] = item

	_loaded = not _levels_by_id.is_empty()
	return _loaded


func get_level_count() -> int:
	return _levels_by_id.size()


func has_level(level_id: int) -> bool:
	return _levels_by_id.has(level_id)


func get_level(level_id: int) -> Dictionary:
	if not _loaded:
		load_levels()
	return _levels_by_id.get(level_id, {})


func get_levels_in_range(start_id: int, end_id: int) -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	for id in range(start_id, end_id + 1):
		if _levels_by_id.has(id):
			out.append(_levels_by_id[id])
	return out
