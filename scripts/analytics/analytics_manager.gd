extends Node
## Consent-aware, offline-safe analytics logger. Never blocks gameplay.

const MAX_BUFFERED_EVENTS := 200

var _session_start_msec: int = 0
var _event_buffer: Array[Dictionary] = []


func _ready() -> void:
	_session_start_msec = Time.get_ticks_msec()
	EventBus.level_started.connect(func(id): track_event("level_started", {"level_id": id}))
	EventBus.level_completed.connect(func(id, moves, stars, _coins):
		track_event("level_completed", {"level_id": id, "moves": moves, "stars": stars})
	)
	EventBus.level_abandoned.connect(func(id, moves):
		track_event("level_abandoned", {"level_id": id, "moves": moves})
	)


func is_enabled() -> bool:
	return bool(SaveManager.get_setting("analytics_consent", true))


func track_event(event_name: String, params: Dictionary = {}) -> void:
	if not is_enabled():
		return
	var entry := {
		"event": event_name,
		"timestamp": Time.get_unix_time_from_system(),
		"session_sec": int((Time.get_ticks_msec() - _session_start_msec) / 1000.0),
		"params": params,
	}
	_event_buffer.append(entry)
	if _event_buffer.size() > MAX_BUFFERED_EVENTS:
		_event_buffer.pop_front()


func get_session_duration_seconds() -> int:
	return int((Time.get_ticks_msec() - _session_start_msec) / 1000.0)


func get_recent_events() -> Array[Dictionary]:
	return _event_buffer.duplicate()
