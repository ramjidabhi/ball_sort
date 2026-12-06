extends Node
## Robust versioned save system with atomic writes, backup recovery, and checksum verification.

const SAVE_VERSION := 1
const SAVE_PATH := "user://color_flow_save.json"
const BACKUP_PATH := "user://color_flow_save.bak.json"
const TEMP_PATH := "user://color_flow_save.tmp.json"

var data: Dictionary = {}


func _ready() -> void:
	load_save()


## Returns the default save dictionary for a fresh install.
func create_default_save() -> Dictionary:
	return {
		"version": SAVE_VERSION,
		"current_level": 1,
		"highest_unlocked_level": 1,
		"completed_levels": {}, # level_id (String) -> {"stars": int, "best_moves": int}
		"coins": GameConfig.ECONOMY["starting_coins"],
		"hints": GameConfig.ECONOMY["starting_hints"],
		"extra_bottles": GameConfig.ECONOMY["starting_extra_bottles"],
		"win_streak": 0,
		"best_streak": 0,
		"total_moves": 0,
		"total_hints_used": 0,
		"total_undos_used": 0,
		"total_extra_bottles_used": 0,
		"unlocked_themes": ["midnight_aurora"],
		"selected_theme": "midnight_aurora",
		"unlocked_skins": ["classic_vial"],
		"selected_skin": "classic_vial",
		"remove_ads": false,
		"daily_reward_day": 0,
		"last_daily_claim_date": "",
		"settings": {
			"music_volume": 0.75,
			"sfx_volume": 0.9,
			"muted": false,
			"haptics": true,
			"colorblind_mode": false,
			"low_end_graphics": false,
			"reduced_animation": false,
			"analytics_consent": true,
			"personalized_ads_consent": false,
			"consent_prompted": false,
		},
		"active_puzzle": {}, # Saved mid-level state for crash/exit recovery
	}


## Loads save data from primary file, falling back to backup if corrupted.
func load_save() -> void:
	var loaded := _try_read_verified(SAVE_PATH)
	if loaded.is_empty():
		loaded = _try_read_verified(BACKUP_PATH)
	if loaded.is_empty():
		data = create_default_save()
		save_game()
		return

	data = _migrate_save(loaded)


## Atomically writes save data with SHA-256 integrity envelope and backup rotation.
func save_game() -> bool:
	if data.is_empty():
		data = create_default_save()
	data["version"] = SAVE_VERSION

	var payload_json := JSON.stringify(data)
	var checksum := payload_json.sha256_text()
	var envelope := {
		"checksum": checksum,
		"payload_json": payload_json,
	}
	var envelope_json := JSON.stringify(envelope)

	var tmp_file := FileAccess.open(TEMP_PATH, FileAccess.WRITE)
	if tmp_file == null:
		return false
	tmp_file.store_string(envelope_json)
	tmp_file.flush()
	tmp_file.close()

	# Rotate current primary to backup before replacing primary
	if FileAccess.file_exists(SAVE_PATH):
		var existing := FileAccess.get_file_as_string(SAVE_PATH)
		if not existing.is_empty():
			var bak := FileAccess.open(BACKUP_PATH, FileAccess.WRITE)
			if bak != null:
				bak.store_string(existing)
				bak.flush()
				bak.close()

	var err := DirAccess.rename_absolute(
		ProjectSettings.globalize_path(TEMP_PATH),
		ProjectSettings.globalize_path(SAVE_PATH)
	)
	if err != OK:
		# Fallback direct write if rename across virtual paths is restricted
		var direct := FileAccess.open(SAVE_PATH, FileAccess.WRITE)
		if direct == null:
			return false
		direct.store_string(envelope_json)
		direct.flush()
		direct.close()
	return true


## Saves the active in-progress puzzle state and undo history.
func save_active_puzzle(level_id: int, state: PuzzleState, undo_history: Array) -> void:
	if state == null:
		clear_active_puzzle()
		return
	data["active_puzzle"] = {
		"level_id": level_id,
		"state": state.serialize(),
		"undo_history": undo_history,
	}
	save_game()


## Clears the saved in-progress puzzle state (e.g., upon completion).
func clear_active_puzzle() -> void:
	data["active_puzzle"] = {}
	save_game()


## Returns the saved active puzzle dictionary if valid, or empty Dictionary.
func get_active_puzzle() -> Dictionary:
	var active = data.get("active_puzzle", {})
	if active is Dictionary and active.has("level_id") and active.has("state"):
		return active
	return {}


## Records level completion, stars, best moves, and unlocks the next level.
func record_level_completion(level_id: int, moves: int, stars: int) -> void:
	var completed: Dictionary = data.get("completed_levels", {})
	var key := str(level_id)
	var prev: Dictionary = completed.get(key, {})
	var best_stars := maxi(stars, int(prev.get("stars", 0)))
	var prev_best_moves := int(prev.get("best_moves", 999999))
	var best_moves := mini(moves, prev_best_moves)
	completed[key] = {"stars": best_stars, "best_moves": best_moves}
	data["completed_levels"] = completed

	var next_level := mini(GameConfig.TOTAL_LEVELS, level_id + 1)
	if next_level > int(data.get("highest_unlocked_level", 1)):
		data["highest_unlocked_level"] = next_level
	data["current_level"] = next_level
	data["win_streak"] = int(data.get("win_streak", 0)) + 1
	data["best_streak"] = maxi(int(data.get("best_streak", 0)), int(data["win_streak"]))
	clear_active_puzzle()


func is_level_completed(level_id: int) -> bool:
	return data.get("completed_levels", {}).has(str(level_id))


func get_level_stars(level_id: int) -> int:
	var entry: Dictionary = data.get("completed_levels", {}).get(str(level_id), {})
	return int(entry.get("stars", 0))


func get_completed_count() -> int:
	return data.get("completed_levels", {}).size()


func get_setting(key: String, default_val: Variant = null) -> Variant:
	return data.get("settings", {}).get(key, default_val)


func set_setting(key: String, value: Variant) -> void:
	if not data.has("settings") or not (data["settings"] is Dictionary):
		data["settings"] = {}
	data["settings"][key] = value
	save_game()
	EventBus.settings_changed.emit()


func _try_read_verified(path: String) -> Dictionary:
	if not FileAccess.file_exists(path):
		return {}
	var text := FileAccess.get_file_as_string(path)
	if text.is_empty():
		return {}
	var parsed = JSON.parse_string(text)
	if not (parsed is Dictionary):
		return {}
	if not parsed.has("checksum") or not parsed.has("payload_json"):
		return {}
	var payload_json := str(parsed["payload_json"])
	var expected := payload_json.sha256_text()
	if expected != str(parsed["checksum"]):
		push_warning("SaveManager: Checksum mismatch in %s" % path)
		return {}
	var payload = JSON.parse_string(payload_json)
	if not (payload is Dictionary):
		return {}
	return payload


func _migrate_save(loaded: Dictionary) -> Dictionary:
	var defaults := create_default_save()
	var merged := defaults.duplicate(true)
	for k in loaded.keys():
		if k == "settings" and loaded[k] is Dictionary:
			for sk in loaded[k].keys():
				merged["settings"][sk] = loaded[k][sk]
		else:
			merged[k] = loaded[k]
	merged["version"] = SAVE_VERSION
	return merged
