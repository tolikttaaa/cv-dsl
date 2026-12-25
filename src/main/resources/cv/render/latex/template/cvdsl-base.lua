-- ============================================================================
-- cvdsl-base.lua — page breaks for cvdsl-base.sty
--
-- cvdsl.keep_together(number) prepares a vertical box for the page. Afterwards,
-- the page can break only at the places of \cvdslAllowPageBreak. A page cannot
-- break inside a box, so boxes and tables with such a place are replaced by
-- their lines, which stay at the same position.
-- ============================================================================

cvdsl = cvdsl or {}

local hlist, vlist, rule = node.id("hlist"), node.id("vlist"), node.id("rule")
local glue, kern, penalty = node.id("glue"), node.id("kern"), node.id("penalty")
local glyph, disc, whatsit = node.id("glyph"), node.id("disc"), node.id("whatsit")

-- These cannot move out of their line, or they draw something.
local fixed = {}
for _, name in ipairs { "pdf_start_link", "pdf_end_link", "pdf_literal", "special" } do
  fixed[node.subtype(name)] = true
end

local NO_BREAK = 10000
local allowed = luatexbase.registernumber("cvdsl@allowed")

local function is_allowed_break(n)
  return n.id == penalty and node.has_attribute(n, allowed)
end

local function is_box(n)
  return n.id == hlist or n.id == vlist
end

local function is_visible(n)
  if is_box(n) then
    for part in node.traverse(n.list) do
      if is_visible(part) then return true end
    end
    return false
  end
  return n.id == glyph or n.id == disc or (n.id == rule and n.width ~= 0) or (n.id == glue and n.leader)
    or (n.id == whatsit and fixed[n.subtype])
end

-- Finds the vertical box that is everything one can see of the box n. Returns it,
-- how far it is to the right and below the reference point of n, and copies of
-- the nodes before and after it that have an effect, such as page marks.
local function only_vertical_box(n)
  if n.id == vlist then return n, 0, 0, {}, {} end
  local found
  for part in node.traverse(n.list) do
    if is_visible(part) then
      if found or not is_box(part) then return nil end
      found = part
    end
  end
  if not found then return nil end
  local box, right, down, before, after = only_vertical_box(found)
  if not box then return nil end
  local behind = false
  local first = {}
  for part in node.traverse(n.list) do
    if part == found then
      behind = true
    elseif part.id == whatsit then
      table.insert(behind and after or first, node.copy(part))
    end
  end
  for _, part in ipairs(before) do table.insert(first, part) end
  right = right + node.dimensions(n.glue_set, n.glue_sign, n.glue_order, n.list, found)
  return box, right, down + found.shift, first, after
end

local function has_allowed_break(head)
  for part in node.traverse_id(penalty, head) do
    if is_allowed_break(part) then return true end
  end
  return false
end

local open_boxes

-- Replaces the box n of a list by its lines if it contains an allowed break.
local function open_box(head, n)
  local box, right, down, before, after = only_vertical_box(n)
  if not box then return head end
  box.list = open_boxes(box.list)
  -- The content of a box with a given height is stretched, so it cannot be split.
  if box.glue_sign ~= 0 or not has_allowed_break(box.list) then return head end

  local function add(part) head = node.insert_before(head, n, part) end
  local function add_space(space)
    if space == 0 then return end
    local part = node.new(kern, 1)
    part.kern = space
    add(part)
  end

  for _, part in ipairs(before) do add(part) end
  add_space(n.height - box.height + down)
  local rest = n.depth - box.depth - down
  -- Space at the end becomes the depth of an empty box, because TeX accepts a bit
  -- of depth at the end of a page. So the lines need as much space as the box.
  local last = node.tail(box.list)
  while last.id == kern do
    rest = rest + last.kern
    last = last.prev
    last.next = nil
  end
  local part = box.list
  while part do
    local following = part.next
    if part.id == rule then
      part.width = box.width
      part = node.hpack(part)
    end
    if is_box(part) then
      part.shift = part.shift + right + n.shift
    elseif part.id == glue then
      part.stretch, part.shrink = 0, 0
    end
    add(part)
    part = following
  end
  if rest > 0 then
    local space = node.new(hlist)
    space.depth = rest
    add(space)
  else
    add_space(rest)
  end
  for _, part in ipairs(after) do add(part) end
  return (node.remove(head, n))
end

open_boxes = function(head)
  local n = head
  while n do
    local following = n.next
    if is_box(n) then head = open_box(head, n) end
    n = following
  end
  return head
end

-- Without a penalty, TeX can also break at a space that follows a box.
local function forbid_other_breaks(head)
  for n in node.traverse(head) do
    if n.id == penalty and not is_allowed_break(n) then
      n.penalty = NO_BREAK
    elseif n.id == glue and n.prev and n.prev.id ~= glue and n.prev.id ~= penalty then
      local forbidden = node.new(penalty)
      forbidden.penalty = NO_BREAK
      head = node.insert_before(head, n, forbidden)
    end
  end
  return head
end

function cvdsl.keep_together(number)
  local box = tex.box[number]
  -- The first node is there only for TeX, see \cvdslKeepTogether.
  local head = node.remove(box.list, box.list)
  box.list = forbid_other_breaks(open_boxes(head))
end
