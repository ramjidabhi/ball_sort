class_name PuzzleState
extends RefCounted
## Immutable-friendly puzzle state model independent of Godot scene nodes.

var bottles: Array[BottleData] = []
var capacity: int = 4
var move_count: int = 0
var extra_bottles_added: int = 0


func _init(p_bottles: Array[BottleData] = [], p_capacity: int = 4, p_move_count: int = 0, p_extra: int = 0) -> void:
	capacity = maxi(1, p_capacity)
	move_count = maxi(0, p_move_count)
	extra_bottles_added = maxi(0, p_extra)
	bottles = []
	for b in p_bottles:
		bottles.append(b.duplicate_bottle())


## Creates a PuzzleState from a 2D array of bottle layer arrays.
static func from_config(config: Array, p_capacity: int = 4) -> PuzzleState:
	var bottle_list: Array[BottleData] = []
	for raw_bottle in config:
		bottle_list.append(BottleData.from_array(raw_bottle, p_capacity))
	return PuzzleState.new(bottle_list, p_capacity, 0, 0)


## Returns true when every bottle is either empty or completely filled with a single color.
func is_won() -> bool:
	if bottles.is_empty():
		return false
	var has_liquid := false
	for b in bottles:
		if not b.is_empty():
			has_liquid = true
			if not b.is_completed():
				return false
	return has_liquid


## Returns the number of empty bottles currently in the state.
func empty_bottle_count() -> int:
	var count := 0
	for b in bottles:
		if b.is_empty():
			count += 1
	return count


## Adds a new empty bottle (for the Extra Bottle power-up).
func add_empty_bottle() -> void:
	bottles.append(BottleData.new(capacity))
	extra_bottles_added += 1


## Removes the last empty bottle (used when undoing an extra bottle or resetting).
func remove_last_bottle() -> void:
	if not bottles.is_empty():
		bottles.pop_back()
		extra_bottles_added = maxi(0, extra_bottles_added - 1)


## Returns a canonical order-independent key for duplicate-state detection in solvers.
func canonical_key() -> String:
	var keys := PackedStringArray()
	for b in bottles:
		keys.append(b.to_key())
	keys.sort()
	return "|".join(keys)


## Creates a deep copy of the entire PuzzleState.
func duplicate_state() -> PuzzleState:
	return PuzzleState.new(bottles, capacity, move_count, extra_bottles_added)


## Serializes the state to a JSON-compatible Dictionary.
func serialize() -> Dictionary:
	var raw_bottles: Array = []
	for b in bottles:
		raw_bottles.append(b.to_array())
	return {
		"capacity": capacity,
		"move_count": move_count,
		"extra_bottles_added": extra_bottles_added,
		"bottles": raw_bottles,
	}


## Restores a PuzzleState from a serialized Dictionary.
static func deserialize(data: Dictionary) -> PuzzleState:
	var cap := int(data.get("capacity", 4))
	var moves := int(data.get("move_count", 0))
	var extra := int(data.get("extra_bottles_added", 0))
	var raw_bottles: Array = data.get("bottles", [])
	var bottle_list: Array[BottleData] = []
	for raw in raw_bottles:
		bottle_list.append(BottleData.from_array(raw, cap))
	return PuzzleState.new(bottle_list, cap, moves, extra)
