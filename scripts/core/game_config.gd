extends Node
## Central configuration for Color Flow: palettes, skins, themes, difficulty tiers, and economy.

const GAME_TITLE := "Color Flow"
const GAME_SUBTITLE := "Water Sort Puzzle"
const TOTAL_LEVELS := 1000
const DEFAULT_BOTTLE_CAPACITY := 4
const MIN_SUPPORTED_ANDROID_SDK := 24 # Android 7.0 (Nougat)
const TARGET_ANDROID_SDK := 35

## High-contrast, visually distinct liquid palette (16 colors) with accessibility symbols.
const LIQUID_COLORS: Array[Dictionary] = [
	{"id": 0, "name": "Ruby", "color": Color("#FF4769"), "highlight": Color("#FF8AA0"), "symbol": "●"},
	{"id": 1, "name": "Azure", "color": Color("#2E86FF"), "highlight": Color("#7AB6FF"), "symbol": "▲"},
	{"id": 2, "name": "Emerald", "color": Color("#1ED778"), "highlight": Color("#79F2B0"), "symbol": "■"},
	{"id": 3, "name": "Amber", "color": Color("#FFB82E"), "highlight": Color("#FFD984"), "symbol": "◆"},
	{"id": 4, "name": "Violet", "color": Color("#9B51E0"), "highlight": Color("#C999F5"), "symbol": "★"},
	{"id": 5, "name": "Cyan", "color": Color("#00D2E6"), "highlight": Color("#7CEEFF"), "symbol": "✚"},
	{"id": 6, "name": "Coral", "color": Color("#FF7847"), "highlight": Color("#FFB092"), "symbol": "▼"},
	{"id": 7, "name": "Magenta", "color": Color("#F24CC5"), "highlight": Color("#FA9AE0"), "symbol": "◉"},
	{"id": 8, "name": "Lime", "color": Color("#9BE028"), "highlight": Color("#C8F27E"), "symbol": "✦"},
	{"id": 9, "name": "Indigo", "color": Color("#5548E6"), "highlight": Color("#968DF5"), "symbol": "◈"},
	{"id": 10, "name": "Teal", "color": Color("#14A89E"), "highlight": Color("#64D9D0"), "symbol": "⬟"},
	{"id": 11, "name": "Gold", "color": Color("#E5C72E"), "highlight": Color("#F5E27C"), "symbol": "☀"},
	{"id": 12, "name": "Crimson", "color": Color("#C42442"), "highlight": Color("#EA6B82"), "symbol": "✖"},
	{"id": 13, "name": "Sky", "color": Color("#68C5FF"), "highlight": Color("#AEDFFF"), "symbol": "☁"},
	{"id": 14, "name": "Mint", "color": Color("#5EF2B8"), "highlight": Color("#A9FADD"), "symbol": "✿"},
	{"id": 15, "name": "Plum", "color": Color("#7D2E68"), "highlight": Color("#BA6CA5"), "symbol": "⬢"},
]

## Difficulty tier metadata matching the 1,000-level specification.
const DIFFICULTY_TIERS: Array[Dictionary] = [
	{"id": "beginner", "label": "Beginner", "min_level": 1, "max_level": 100, "accent": Color("#2ED573")},
	{"id": "easy", "label": "Easy", "min_level": 101, "max_level": 250, "accent": Color("#1E90FF")},
	{"id": "normal", "label": "Normal", "min_level": 251, "max_level": 450, "accent": Color("#00D2E6")},
	{"id": "medium", "label": "Medium", "min_level": 451, "max_level": 650, "accent": Color("#FFB82E")},
	{"id": "hard", "label": "Hard", "min_level": 651, "max_level": 800, "accent": Color("#FF7847")},
	{"id": "expert", "label": "Expert", "min_level": 801, "max_level": 950, "accent": Color("#FF4769")},
	{"id": "master", "label": "Master", "min_level": 951, "max_level": 1000, "accent": Color("#9B51E0")},
]

## Original background themes.
const THEMES: Dictionary = {
	"midnight_aurora": {
		"id": "midnight_aurora",
		"name": "Midnight Aurora",
		"top_color": Color("#0D1024"),
		"bottom_color": Color("#1A234A"),
		"accent": Color("#5CE1E6"),
		"card_bg": Color("#171E3B"),
		"cost": 0,
	},
	"deep_ocean": {
		"id": "deep_ocean",
		"name": "Deep Ocean",
		"top_color": Color("#071C2C"),
		"bottom_color": Color("#0E3C56"),
		"accent": Color("#38BDF8"),
		"card_bg": Color("#0D2C42"),
		"cost": 250,
	},
	"sunset_dusk": {
		"id": "sunset_dusk",
		"name": "Sunset Dusk",
		"top_color": Color("#221232"),
		"bottom_color": Color("#4A1E44"),
		"accent": Color("#FF7847"),
		"card_bg": Color("#32183E"),
		"cost": 350,
	},
	"emerald_grove": {
		"id": "emerald_grove",
		"name": "Emerald Grove",
		"top_color": Color("#0B201C"),
		"bottom_color": Color("#143D34"),
		"accent": Color("#2ED573"),
		"card_bg": Color("#102E27"),
		"cost": 450,
	},
}

## Original bottle skin designs.
const BOTTLE_SKINS: Dictionary = {
	"classic_vial": {
		"id": "classic_vial",
		"name": "Classic Vial",
		"shape": "vial",
		"cost": 0,
	},
	"crystal_flask": {
		"id": "crystal_flask",
		"name": "Crystal Flask",
		"shape": "flask",
		"cost": 300,
	},
	"rounded_amphora": {
		"id": "rounded_amphora",
		"name": "Rounded Amphora",
		"shape": "amphora",
		"cost": 400,
	},
	"hex_prism": {
		"id": "hex_prism",
		"name": "Hexagonal Prism",
		"shape": "prism",
		"cost": 550,
	},
}

## Economy configuration.
const ECONOMY := {
	"starting_coins": 150,
	"starting_hints": 3,
	"starting_extra_bottles": 2,
	"base_level_reward": 20,
	"streak_bonus_per_level": 5,
	"max_streak_bonus": 50,
	"hint_cost": 50,
	"extra_bottle_cost": 100,
	"rewarded_ad_coins": 60,
	"daily_rewards": [50, 75, 100, 125, 150, 200, 350],
	"interstitial_frequency_levels": 4,
}


## Returns the color dictionary for a given color_id.
func get_liquid_color_info(color_id: int) -> Dictionary:
	if color_id >= 0 and color_id < LIQUID_COLORS.size():
		return LIQUID_COLORS[color_id]
	return LIQUID_COLORS[0]


## Returns the Color for a given color_id.
func get_liquid_color(color_id: int) -> Color:
	return get_liquid_color_info(color_id)["color"]


## Returns the highlight Color for a given color_id.
func get_liquid_highlight(color_id: int) -> Color:
	return get_liquid_color_info(color_id)["highlight"]


## Returns the accessibility symbol for a given color_id.
func get_liquid_symbol(color_id: int) -> String:
	return get_liquid_color_info(color_id)["symbol"]


## Returns the difficulty tier dictionary for a 1-based level ID.
func get_tier_for_level(level_id: int) -> Dictionary:
	for tier in DIFFICULTY_TIERS:
		if level_id >= tier["min_level"] and level_id <= tier["max_level"]:
			return tier
	return DIFFICULTY_TIERS[0]
