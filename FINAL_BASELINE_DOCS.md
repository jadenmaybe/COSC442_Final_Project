# Final Baseline Documentation for Halls of 7800

### Strengths:
- Stronger passing test suite, compared to before

### Weaknesses: 
- Mutation coverage 
- Branch coverage

## Tests:
- 180/180 passing tests

### Test Branch Coverage:
- 665/3228 (20.60%) overall coverage
  
### Tested Class Branch Coverage: 
(previously listed classes, not all modified test suites listed here)
- CombatResolver — 73.33% (+33.33%)
- EffectManager — 64.71% (+25.49%)
- GameSession — 65.56% (+45.79%)
- TurnScheduler — 61.76% (+5.88%)
- UseItemCommand — 69.00% (+63.00%)
- DungeonGenerator — 35.71% (+0.00%)
- Inventory — 76.19% (+26.19%)
- HighScoreTable — 94.44% (+83.33%)
- ReplayRunner — 100.00% (+0.00%)
- FieldOfView — 88.89% (+5.56%)
- Pathfinder — 86.00% (+4.00%)
- Position — 50.00% (+50.00%)

## PIT Mutation Testing Results:
- Overall Mutation Coverage: 21% (1095/5259)
Previous classes with many surviving mutants, after new test suites:
- engine/GameSession.java - 117/246
- entity/MonsterAi.java - 91/141
- engine/UseItemCommand.java - 59/105

### PIT Test Strength Results:
- Overall Test Strength: 54% (1095/2045)

## SpotBugs Results:
- 20 unresolved SpotBugs findings
