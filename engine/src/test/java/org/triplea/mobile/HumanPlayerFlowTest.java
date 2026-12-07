package org.triplea.mobile;

import static org.assertj.core.api.Assertions.assertThat;

import games.strategy.engine.data.GameData;
import games.strategy.engine.data.GamePlayer;
import games.strategy.engine.data.MoveDescription;
import games.strategy.engine.data.ProductionRule;
import games.strategy.engine.data.Resource;
import games.strategy.engine.data.Territory;
import games.strategy.engine.data.Unit;
import games.strategy.engine.data.UnitType;
import games.strategy.engine.history.HistoryNode;
import games.strategy.triplea.delegate.EditDelegate;
import games.strategy.triplea.delegate.remote.IEditDelegate;
import games.strategy.triplea.delegate.data.BattleListing;
import games.strategy.triplea.delegate.data.FightBattleDetails;
import games.strategy.triplea.ui.PlaceData;
import games.strategy.triplea.ui.history.HistoryLog;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.triplea.java.collections.IntegerMap;

/**
 * Drives a game where one nation is controlled by a scripted "human": it buys one unit per turn,
 * never moves, fights any pending battle, places what it can in the first territory the engine
 * accepts and ends its turn. This exercises the {@link MobilePlayer} phase handling end to end.
 */
class HumanPlayerFlowTest {
  @TempDir static Path userRoot;

  @BeforeAll
  static void installMinimap() throws IOException, URISyntaxException {
    MobileEngine.configure(userRoot);
    final Path source = Path.of(HumanPlayerFlowTest.class.getResource("/maps/minimap").toURI());
    final Path target = MobileEngine.getMapsFolder().resolve("minimap");
    try (Stream<Path> paths = Files.walk(source)) {
      for (final Path path : paths.toList()) {
        final Path dest = target.resolve(source.relativize(path).toString());
        if (Files.isDirectory(path)) {
          Files.createDirectories(dest);
        } else {
          Files.copy(path, dest);
        }
      }
    }
  }

  @Test
  void scriptedHumanPlaysTwoRounds() {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final String humanNation = gameData.getPlayerList().getPlayers().get(0).getName();

    final ScriptedHuman human = new ScriptedHuman();
    final LocalGameSession session =
        LocalGameSession.create(
            gameData, Map.of(humanNation, PlayerKind.HUMAN), human, new GameEventListener() {});

    session.setUpForSteps();
    int steps = 0;
    while (gameData.getSequence().getRound() < 3 && steps < 400 && !session.isGameOver()) {
      session.runNextStep();
      steps++;
    }
    session.stop();

    assertThat(gameData.getSequence().getRound()).isGreaterThanOrEqualTo(3);
    assertThat(human.purchases).as("human purchase phases").isGreaterThanOrEqualTo(2);
    assertThat(human.movePhases).as("human move phases").isGreaterThanOrEqualTo(2);
    assertThat(human.endTurns).as("human end turns").isGreaterThanOrEqualTo(2);
    assertThat(human.errors).as("engine rejected a human action").isEmpty();
  }

  @Test
  void turnSummaryDescribesTheHumanTurn() {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final String humanNation = gameData.getPlayerList().getPlayers().get(0).getName();

    final ScriptedHuman human = new ScriptedHuman();
    final LocalGameSession session =
        LocalGameSession.create(
            gameData, Map.of(humanNation, PlayerKind.HUMAN), human, new GameEventListener() {});

    session.setUpForSteps();
    int steps = 0;
    while (human.endTurns == 0 && steps < 100 && !session.isGameOver()) {
      session.runNextStep();
      steps++;
    }
    session.stop();

    assertThat(human.turnSummary).isNotBlank().contains(humanNation);
  }

  /** An engine error ends the game loop: the listener is told, so the app does not just look frozen. */
  @Test
  void engineErrorInTheGameLoopIsReported() throws InterruptedException {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final String humanNation = gameData.getPlayerList().getPlayers().get(0).getName();
    final ScriptedHuman failing =
        new ScriptedHuman() {
          @Override
          public Optional<IntegerMap<ProductionRule>> getPurchase(
              final GamePlayer player, final boolean bid, final boolean keepCurrentPurchase) {
            throw new IllegalStateException("boom");
          }
        };
    final java.util.concurrent.ArrayBlockingQueue<String> reported =
        new java.util.concurrent.ArrayBlockingQueue<>(1);
    final LocalGameSession session =
        LocalGameSession.create(
            gameData,
            Map.of(humanNation, PlayerKind.HUMAN),
            failing,
            new GameEventListener() {
              @Override
              public void message(final String title, final String message) {
                if (title.equals("Game stopped")) {
                  reported.offer(message);
                }
              }
            });
    session.start();
    try {
      assertThat(reported.poll(30, java.util.concurrent.TimeUnit.SECONDS)).contains("boom");
    } finally {
      session.stop();
    }
  }

  /**
   * A forum player asks the opponent and saves while the engine waits for their answer: the save
   * is made, and loading it goes on at that same question, as the app's "Ask opponent" relies on.
   */
  @Test
  void saveWhileAskedResumesAtTheQuestion() {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final String humanNation = gameData.getPlayerList().getPlayers().get(0).getName();
    final Path save = userRoot.resolve("asked.tsvg");
    final LocalGameSession[] running = new LocalGameSession[1];
    final ScriptedHuman asking =
        new ScriptedHuman() {
          @Override
          public Optional<IntegerMap<ProductionRule>> getPurchase(
              final GamePlayer player, final boolean bid, final boolean keepCurrentPurchase) {
            if (purchases == 0) {
              running[0].saveGame(save);
            }
            return super.getPurchase(player, bid, keepCurrentPurchase);
          }
        };
    running[0] =
        LocalGameSession.create(
            gameData, Map.of(humanNation, PlayerKind.HUMAN), asking, new GameEventListener() {});
    running[0].setUpForSteps();
    for (int steps = 0; asking.purchases == 0 && steps < 50; steps++) {
      running[0].runNextStep();
    }
    final int askedRound = gameData.getSequence().getRound();
    running[0].stop();

    assertThat(save).exists();
    final GameData loaded = MobileEngine.loadSaveGame(save).orElseThrow();
    final ScriptedHuman resumed = new ScriptedHuman();
    final LocalGameSession session =
        LocalGameSession.create(
            loaded, Map.of(humanNation, PlayerKind.HUMAN), resumed, new GameEventListener() {});
    session.setUpForSteps();
    session.runNextStep();
    session.stop();

    assertThat(resumed.purchases).as("the loaded save asks the same question first").isEqualTo(1);
    assertThat(loaded.getSequence().getRound()).isEqualTo(askedRound);
  }

  @Test
  void humanEditsDuringOwnMovePhase() {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final String humanNation = gameData.getPlayerList().getPlayers().get(0).getName();

    final ScriptedHuman human = new ScriptedHuman();
    final LocalGameSession session =
        LocalGameSession.create(
            gameData, Map.of(humanNation, PlayerKind.HUMAN), human, new GameEventListener() {});
    human.session = session;

    session.setUpForSteps();
    int steps = 0;
    // to the end of the turn: its summary is what a forum game posts
    while (human.endTurns == 0 && steps < 400 && !session.isGameOver()) {
      session.runNextStep();
      steps++;
    }
    session.stop();

    assertThat(human.movePhases).as("human move phases").isPositive();
    assertThat(human.refused).isEqualTo("Edit mode is not enabled");
    assertThat(human.added).isNull();
    assertThat(human.unitsAfter).isEqualTo(human.unitsBefore + 1);
    assertThat(human.editModeOn).isTrue();
    assertThat(historyText(gameData))
        .contains("Turning on Edit Mode")
        .contains("Adding units owned by");
    // the forum review's edit notice looks for this prefix in the summary
    assertThat(human.turnSummary).contains("EDIT: Adding units owned by");
  }

  /**
   * A victory asks whether to play on, like desktop's "Continue Game?"; stopping reports the game
   * as ended instead of leaving the game thread parked unseen (issue #27).
   */
  @Test
  void victoryAsksToContinueAndStoppingEndsTheGame() {
    final Path xml = MobileEngine.listInstalledGames().get(0).getXmlPath();
    final GameData gameData = MobileEngine.parseGame(xml).orElseThrow();
    final ScriptedHuman human =
        new ScriptedHuman() {
          @Override
          public Optional<MoveDescription> getMove(
              final GamePlayer player, final boolean nonCombat, final String stepName) {
            if (movePhases++ == 0) {
              // the enemy capital is the second victory city: Total Victory at the end of the round
              final IEditDelegate edit = session.getRemoteDelegate("edit", IEditDelegate.class);
              edit.setEditMode(true);
              final Territory capital =
                  player.getData().getMap().getTerritoryOrThrow("blue capitol");
              // its defenders would take it straight back in the Italian turn
              edit.removeUnits(capital, List.copyOf(capital.getUnits()));
              refused = edit.changeTerritoryOwner(capital, player);
            }
            return Optional.empty();
          }
        };
    final List<String> asked = new ArrayList<>();
    final String[] ended = new String[1];
    final LocalGameSession session =
        LocalGameSession.create(
            gameData,
            Map.of("Russians", PlayerKind.HUMAN, "Italians", PlayerKind.AI_NONE),
            human,
            new GameEventListener() {
              @Override
              public boolean continueAfterVictory(final String status, final String title) {
                asked.add(title);
                return false;
              }

              @Override
              public void gameEnded(final String message) {
                ended[0] = message;
              }
            });
    human.session = session;

    session.setUpForSteps();
    // a stopped game parks the next step for good: stop asking for steps once it has ended
    for (int steps = 0; ended[0] == null && steps < 400; steps++) {
      session.runNextStep();
    }
    session.stop();

    assertThat(human.refused).as("edit refused").isNull();
    assertThat(asked).singleElement().asString().contains("Victory");
    assertThat(ended[0]).isNotBlank();
  }

  private static String historyText(final GameData gameData) {
    final StringBuilder text = new StringBuilder();
    try (GameData.Unlocker ignored = gameData.acquireReadLock()) {
      final var nodes = gameData.getHistory().getRoot().preorderEnumeration();
      while (nodes.hasMoreElements()) {
        text.append(((HistoryNode) nodes.nextElement()).toString()).append('\n');
      }
    }
    return text.toString();
  }

  private static class ScriptedHuman extends HumanPlayerUiAdapter {
    int purchases;
    int movePhases;
    int endTurns;
    String turnSummary;
    final List<String> errors = new ArrayList<>();
    LocalGameSession session;
    String refused;
    String added;
    int unitsBefore;
    int unitsAfter;
    boolean editModeOn;

    @Override
    public Optional<IntegerMap<ProductionRule>> getPurchase(
        final GamePlayer player, final boolean bid, final boolean keepCurrentPurchase) {
      purchases++;
      final IntegerMap<ProductionRule> purchase = new IntegerMap<>();
      for (final ProductionRule rule : player.getProductionFrontier()) {
        final boolean affordable =
            rule.getCosts().entrySet().stream()
                .allMatch(e -> player.getResources().getQuantity(e.getKey()) >= e.getValue());
        if (affordable && rule.getResults().totalValues() > 0) {
          purchase.put(rule, 1);
          break;
        }
      }
      return purchase.isEmpty() ? Optional.empty() : Optional.of(purchase);
    }

    @Override
    public Optional<MoveDescription> getMove(
        final GamePlayer player, final boolean nonCombat, final String stepName) {
      movePhases++;
      if (session != null && movePhases == 1) {
        editOnce(player);
      }
      return Optional.empty();
    }

    /** Same call path as the app: the edit delegate proxy from the session, on the game thread. */
    private void editOnce(final GamePlayer player) {
      final GameData data = player.getData();
      final IEditDelegate edit = session.getRemoteDelegate("edit", IEditDelegate.class);
      final Territory t =
          data.getMap().getTerritories().stream()
              .filter(x -> !x.isWater() && x.getOwner().equals(player))
              .findFirst()
              .orElseThrow();
      final UnitType type =
          player.getProductionFrontier().getRules().stream()
              .flatMap(r -> r.getResults().keySet().stream())
              .filter(UnitType.class::isInstance)
              .map(UnitType.class::cast)
              .filter(u -> !u.getUnitAttachment().isSea() && !u.getUnitAttachment().isAir())
              .findFirst()
              .orElseThrow();
      unitsBefore = t.getUnitCollection().size();
      refused = edit.addUnits(t, type.create(1, player));
      edit.setEditMode(true);
      added = edit.addUnits(t, type.create(1, player));
      unitsAfter = t.getUnitCollection().size();
      editModeOn = EditDelegate.getEditMode(data.getProperties());
    }

    @Override
    public Optional<FightBattleDetails> chooseBattle(
        final GamePlayer player, final BattleListing battles) {
      return battles.getBattlesMap().entrySet().stream()
          .flatMap(e -> e.getValue().stream().map(t -> Map.entry(e.getKey(), t)))
          .findFirst()
          .map(
              e ->
                  FightBattleDetails.builder()
                      .where(e.getValue())
                      .bombingRaid(e.getKey().isBombingRun())
                      .battleType(e.getKey())
                      .build());
    }

    @Override
    public Optional<PlaceData> getPlacement(final GamePlayer player, final boolean bid) {
      final List<Unit> toPlace = new ArrayList<>(player.getUnitCollection().getUnits());
      if (toPlace.isEmpty()) {
        return Optional.empty();
      }
      // place everything in the first owned territory that has a factory
      for (final Territory territory : player.getData().getMap().getTerritories()) {
        if (territory.getOwner().equals(player)
            && territory.getUnits().stream()
                .anyMatch(u -> u.getUnitAttachment().canProduceUnits())) {
          return Optional.of(new PlaceData(toPlace, territory));
        }
      }
      return Optional.empty();
    }

    @Override
    public void waitForEndTurn(final GamePlayer player) {
      if (endTurns == 0) {
        final HistoryLog log = new HistoryLog();
        log.printFullTurn(player.getData(), false, List.of(player));
        turnSummary = log.toString();
      }
      endTurns++;
    }

    @Override
    public void notifyError(final String error) {
      errors.add(error);
    }

    @Override
    public void notifyMessage(final String message, final String title) {}

    @Override
    public boolean confirm(final String title, final String question) {
      return true;
    }

    @SuppressWarnings("unused")
    private static int total(final IntegerMap<Resource> map) {
      return map.totalValues();
    }
  }
}
