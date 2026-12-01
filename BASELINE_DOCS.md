# Baseline Documentation for Halls of 7800

# Tests:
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

# Test Coverage:
- 665/3228 (20.60%) overall coverage

# PIT Mutation Testing Results:

