-- ============================================================================
-- cvdsl-base.lua — page breaks and page marks for cvdsl-base.sty
--
-- cvdsl.keep_together(number) prepares a vertical box for the page. Afterwards,
-- the page can break only at the places of \cvdslAllowPageBreak. A page cannot
-- break inside a box, so boxes and tables with such a place are replaced by
-- their lines, which stay at the same position.
--
-- cvdsl.mark(number) puts the page mark in a box to the text that it belongs to:
-- the text of the same section or object before the mark, or if there is none
-- yet, the paragraph after it. The other functions are for the hooks of TeX that
-- tell when this paragraph starts.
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

-- ─── Page marks ─────────────────────────────────────────────────────────────
-- TeX builds a list of nodes for the page and for each paragraph, box and table
-- cell that is open. tex.nest has them all, the one of the page at the index 0.

-- The number of the section or object that a node is from. The numbers grow in
-- the order of the document, so a section has the lowest one of its content.
local element = luatexbase.registernumber("cvdsl@element")
-- The nodes of marks that belong to the text after them.
local moving = luatexbase.new_attribute("cvdsl@moving")
local PARSKIP = 3
local VERTICAL = 1

-- Such marks at the end of the page. They cannot be in its list: TeX decides at
-- once if the page breaks there, and afterwards they cannot move any more.
local waiting

local function last_visible(head)
  local last
  for n in node.traverse(head) do
    if is_visible(n) then last = n end
  end
  return last
end

local function element_of(n)
  while is_box(n) do n = last_visible(n.list) end
  return node.get_attribute(n, element) or 0
end

-- Is this text from the same section or object as the mark?
local function has_text_of(text, mark)
  return text ~= nil and element_of(text) >= element_of(mark)
end

-- Inserts nodes into a list behind the node n, which can be the head of the list.
local function insert_behind(list, n, nodes)
  local last, following = node.tail(nodes), n.next
  n.next, nodes.prev = nodes, n
  if following then
    last.next, following.prev = following, last
  else
    list.tail = last
  end
end

-- Removes the marks behind the last text of a list that belong to the text after them.
local function take_moving(list)
  local n = (last_visible(list.head.next) or list.head).next
  local first, last
  while n do
    local before, following = n.prev, n.next
    if node.has_attribute(n, moving) then
      before.next = following
      if following then following.prev = before else list.tail = before end
      n.prev, n.next = last, nil
      if last then last.next = n else first = n end
      last = n
    end
    n = following
  end
  return first
end

local function wait(marks)
  if waiting then
    insert_behind({}, node.tail(waiting), marks)
  else
    waiting = marks
  end
end

-- The last text of the page, and the node behind which a mark for it can stand.
-- TeX adds new nodes to the list of the page first. From time to time, it moves
-- them to tex.lists.page_head, where the last node has to stay the last one.
local function end_of_page(page)
  local text = last_visible(page.head.next)
  if text then return text, text end
  text = last_visible(tex.lists.page_head)
  return text, text and text.next and text or page.head
end

-- Not every text is a paragraph: a waiting mark can also belong to a box or a table.
local function settle(page)
  if not waiting then return end
  local text, place = end_of_page(page)
  if has_text_of(text, waiting) then
    insert_behind(page, place, waiting)
    waiting = nil
  end
end

function cvdsl.settle_marks()
  if tex.nest.ptr == 0 then settle(tex.nest.top) end
end

-- The numbers of the last text that TeX took from the page, and of the last text
-- on the finished pages.
local taken, finished = 0, 0

luatexbase.add_to_callback("pre_output_filter", function(head)
  local text = last_visible(head)
  if text then taken = element_of(text) end
  return true
end, "cvdsl.taken")

function cvdsl.finish_page()
  finished = taken
end

local function mark_page(page, mark)
  settle(page)
  local text, place = end_of_page(page)
  if has_text_of(text, mark) then
    insert_behind(page, place, mark)
  elseif element_of(mark) <= finished then
    node.flush_list(mark)
    tex.sprint(luatexbase.registernumber("catcodetable@atletter"), "\\cvdsl@markfinished")
  else
    wait(mark)
  end
end

local function mark_list(list, mark)
  local text = last_visible(list.head.next)
  local has_text = has_text_of(text, mark)
  local is_vertical = math.abs(list.mode) == VERTICAL
  local is_paragraph = list.mode > VERTICAL

  local place = list.tail
  if has_text and is_vertical then
    place = text
  elseif has_text or not is_paragraph then
    -- TeX removes the space at the end of a line or a box only if nothing follows it.
    while place ~= list.head and place.id == glue do place = place.prev end
  end
  if not has_text and (is_vertical or is_paragraph) then
    for n in node.traverse(mark) do node.set_attribute(n, moving, 1) end
  end
  insert_behind(list, place, mark)
end

function cvdsl.mark(number)
  local box = tex.box[number]
  local mark = box.list
  box.list = nil
  if tex.nest.ptr == 0 then
    mark_page(tex.nest.top, mark)
  else
    mark_list(tex.nest.top, mark)
  end
end

-- TeX adds \parskip before a paragraph only if something is above it. In a box that
-- started with a mark, this space would move the baseline of the first line.
local function remove_first_parskip(list)
  local first = list.head.next
  for n in node.traverse(first) do
    if n.id ~= glue or n.subtype ~= PARSKIP then return end
  end
  node.flush_list(first)
  list.head.next, list.tail = nil, list.head
end

function cvdsl.start_paragraph()
  local outer = tex.nest[tex.nest.ptr - 1]
  local marks
  if tex.nest.ptr == 1 then
    settle(outer)
    marks, waiting = waiting, nil
  else
    marks = take_moving(outer)
    if marks then remove_first_parskip(outer) end
  end
  if marks then node.write(marks) end
end

-- An object can start before the paragraph of the last one ends.
function cvdsl.end_paragraph()
  if tex.nest.ptr > 1 then return end
  local paragraph = tex.nest.top
  local marks = take_moving(paragraph)
  if not marks then return end
  -- TeX removes the space at the end, but could not do so because of the marks.
  local space = paragraph.tail
  if space.id == glue then
    paragraph.tail = space.prev
    paragraph.tail.next = nil
    node.free(space)
  end
  wait(marks)
end
