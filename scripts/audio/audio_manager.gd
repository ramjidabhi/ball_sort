extends Node
## Manages background music, pooled sound effects, and haptic feedback.

const SFX_POOL_SIZE := 8

var _music_player: AudioStreamPlayer
var _sfx_pool: Array[AudioStreamPlayer] = []
var _sfx_cursor: int = 0
var _sfx_streams: Dictionary = {}


func _ready() -> void:
	_setup_players()
	_load_audio_assets()
	_apply_settings()
	EventBus.settings_changed.connect(_apply_settings)
	EventBus.bottle_skin_changed.connect(func(_s): play_sfx("click"))


func _setup_players() -> void:
	_music_player = AudioStreamPlayer.new()
	_music_player.bus = "Master"
	add_child(_music_player)

	for _i in range(SFX_POOL_SIZE):
		var p := AudioStreamPlayer.new()
		p.bus = "Master"
		add_child(p)
		_sfx_pool.append(p)


func _load_audio_assets() -> void:
	var sfx_files := {
		"click": "res://assets/audio/sfx_click.wav",
		"select": "res://assets/audio/sfx_select.wav",
		"pour": "res://assets/audio/sfx_pour.wav",
		"invalid": "res://assets/audio/sfx_invalid.wav",
		"victory": "res://assets/audio/sfx_victory.wav",
		"reward": "res://assets/audio/sfx_reward.wav",
	}
	for key in sfx_files.keys():
		var path: String = sfx_files[key]
		if ResourceLoader.exists(path):
			_sfx_streams[key] = load(path)

	var music_path := "res://assets/audio/music_ambient.wav"
	if ResourceLoader.exists(music_path):
		var stream = load(music_path)
		if stream is AudioStreamWAV:
			stream.loop_mode = AudioStreamWAV.LOOP_FORWARD
		_music_player.stream = stream
		if not _music_player.playing:
			_music_player.play()


## Plays a named sound effect using the pooled AudioStreamPlayers.
func play_sfx(sfx_name: String, pitch_scale: float = 1.0) -> void:
	if bool(SaveManager.get_setting("muted", false)):
		return
	var vol := float(SaveManager.get_setting("sfx_volume", 0.9))
	if vol <= 0.01:
		return
	if not _sfx_streams.has(sfx_name):
		return

	var player := _sfx_pool[_sfx_cursor]
	_sfx_cursor = (_sfx_cursor + 1) % SFX_POOL_SIZE
	player.stream = _sfx_streams[sfx_name]
	player.volume_db = linear_to_db(vol)
	player.pitch_scale = pitch_scale
	player.play()


## Triggers light handheld vibration on supported Android devices when haptics are enabled.
func trigger_haptic(duration_ms: int = 25) -> void:
	if bool(SaveManager.get_setting("haptics", true)):
		if OS.has_feature("mobile") or OS.has_feature("android"):
			Input.vibrate_handheld(duration_ms)


func _apply_settings() -> void:
	var muted := bool(SaveManager.get_setting("muted", false))
	var music_vol := float(SaveManager.get_setting("music_volume", 0.75))
	if muted or music_vol <= 0.01:
		_music_player.volume_db = -80.0
	else:
		_music_player.volume_db = linear_to_db(music_vol * 0.45)
