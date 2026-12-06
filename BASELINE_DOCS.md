# Initial Baseline Documentation for Halls of 7800

## Strengths:
- All tests currently pass

## Weaknesses: 
- Overall low mutation coverage
- Overall low branch coverage

### Bugs
- Five known bugs documented in BUGS.md
  
## Tests:
- 14/14 Passing Tests
  - CombatResolverTest
    - hitDealsRolledDamageMinusArmor()
  
  - EffectManagerTest
    - repeatedPoisonIntensifies()
  
  - GameSessionTest
    - movingIntoOpenFloorTakesATurn()
    - walkingIntoAClosedDoorOpensIt()
  
  - TurnSchedulerTest
    - fasterActorActsMoreOften()
  
  - UseItemCommandTest
    - drinkingAnUnknownPotionIdentifiesIt()
  
  - DungeonGeneratorTest
    - sameSeedProducesSameFloor()
  
  - InventoryTest
    - matchingPotionsShareOneSlot()
  
  - HighScoreTableTest
    - entriesAreKeptHighestFirst()
  
  - ReplayRunnerTest
    - savedRecordReplaysToTheSameState()

  - FieldOFViewTest
    - wallHidesTilesBehindIt()

  - PathfinderTest
    - findsShortestPathAroundAWall()

  - PositionTest
    - stepEastIncreasesColumn()
    - stepNorthDecreasesRow()

### Test Branch Coverage:
- 665/3228 (20.60%) overall coverage
  
### Tested Class Branch Coverage:
- CombatResolver - 40.00%
- EffectManager - 39.22%
- GameSession - 19.77%
- TurnScheduler - 55.88%
- UseItemCommand - 6.00%
- DungeonGenerator - 35.71%
- Inventory - 50.00%
- HighScoreTable - 11.11%
- ReplayRunner - 100%
- FieldOfView - 83.33%
- Pathfinder - 82.00%
- Position - 0.00%

## PIT Mutation Testing Results:
- Overall Mutation Coverage: 9% (442/5196)
Classes with many surviving mutants:
- engine/GameSession.java - 33/231
- entity/MonsterAi.java - 0/141 
- engine/UseItemCommand.java - 6/105

### PIT Test Strength Results:
- Overall Test Strength: 40% (442/1115)

## SpotBugs Results:
- 48 SpotBugs findings
