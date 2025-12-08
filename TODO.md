# Fix: Stories and Columns Not Appearing in Board

## Problem
Stories are associated with a fixed StoryColumn enum (BACKLOG, IN_PROGRESS, DONE), but the system allows adding dynamic BoardColumn entities. New columns can't hold stories because there's no corresponding enum value.

## Solution
Change stories to be associated with BoardColumn ids instead of the enum.

## Steps
- [ ] Change Story.column from StoryColumn to long columnId
- [ ] Update StoryRepo interfaces and implementations to work with columnId
- [ ] Update BoardController.view to group stories by BoardColumn
- [ ] Update StoryController to use columnId
- [ ] Update templates to use column ids
- [ ] Update moveStory to set columnId
- [ ] Test by adding stories and columns

## Files to Edit
- Story.java
- StoryRepo.java (interface)
- StoryRepoMem.java (implementation)
- BoardController.java
- StoryController.java
- board.html
- story-form.html
