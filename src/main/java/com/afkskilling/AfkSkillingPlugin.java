package com.afkskilling;

import com.google.inject.Provides;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameState;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "AFK Skilling",
	description = "Dims the screen while you AFK skill, then pulses a soft full-screen glow when you go idle",
	tags = {"afk", "idle", "skilling", "fishing", "mining", "stars", "woodcutting", "sailing", "notifier", "dim"}
)
public class AfkSkillingPlugin extends Plugin
{
	// gameval has no constant for "no animation"; the legacy AnimationID.IDLE is deprecated.
	static final int NO_ANIMATION = -1;
	private static final int INVENTORY_SLOTS = 28;
	private static final int LOGOUT_WARNING_CLIENT_TICKS = 30_000 / Constants.CLIENT_TICK_LENGTH;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private AfkSkillingConfig config;

	@Inject
	private AfkTracker tracker;

	@Inject
	private MissedMessages missedMessages;

	@Inject
	private AfkOverlay overlay;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private KeyManager keyManager;

	@Inject
	private MouseManager mouseManager;

	private List<AfkActivity> activities = List.of();
	private WorldPoint lastLocation;
	private String lastDebug;
	private boolean inventoryFull;

	private final KeyListener keyListener = new KeyListener()
	{
		@Override
		public void keyPressed(KeyEvent e)
		{
			userInput();
		}

		@Override
		public void keyTyped(KeyEvent e)
		{
		}

		@Override
		public void keyReleased(KeyEvent e)
		{
		}
	};

	private final MouseAdapter mouseListener = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent e)
		{
			userInput();
			return e;
		}
	};

	private void userInput()
	{
		tracker.userInput(config.liftSeconds());
		missedMessages.clear();
	}

	@Override
	protected void startUp()
	{
		// Built per start: Repeating keeps per-tick state that must not survive a restart.
		activities = List.of(
			new Fishing(), new Mining(), new Woodcutting(), new Salvaging(), new GemstoneCrab(),
			Repeating.plankMake(), Repeating.campfire(), Repeating.cooking(), Repeating.furnace(), Repeating.anvil(),
			Repeating.glassblowing(), Repeating.spinning(), Repeating.bowCutting(), Repeating.altarBones(),
			Repeating.libationBowl());
		// Without this, enabling the plugin mid Plank Make reads the next inventory change as newly full.
		clientThread.invoke(() ->
		{
			ItemContainer inventory = client.getItemContainer(InventoryID.INV);
			inventoryFull = inventory != null && inventory.count() == INVENTORY_SLOTS;
		});
		overlayManager.add(overlay);
		keyManager.registerKeyListener(keyListener);
		mouseManager.registerMouseListener(mouseListener);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		keyManager.unregisterKeyListener(keyListener);
		mouseManager.unregisterMouseListener(mouseListener);
		tracker.reset();
		missedMessages.clear();
		lastLocation = null;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			tracker.reset();
			missedMessages.clear();
			lastLocation = null;
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		ChatMessageType type = event.getType();
		if ((type != ChatMessageType.PRIVATECHAT && type != ChatMessageType.MODPRIVATECHAT) || !config.missedMessages())
		{
			return;
		}
		if (tracker.dimmed() || tracker.phase() == AfkTracker.Phase.ALERT)
		{
			missedMessages.add(
				Text.toJagexName(Text.removeTags(event.getName())),
				Text.unescapeJagex(Text.removeFormattingTags(event.getMessage())));
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (event.getActor() == client.getLocalPlayer() && event.getHitsplat().getAmount() > 0)
		{
			tracker.alert("Attacked");
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.INV)
		{
			return;
		}
		// Only on the change to full: Plank Make runs with a full inventory the whole time.
		boolean full = event.getItemContainer().count() == INVENTORY_SLOTS;
		if (full && !inventoryFull)
		{
			tracker.alert("Full");
		}
		inventoryFull = full;
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}
		WorldPoint location = player.getWorldLocation();
		boolean idle = player.getAnimation() == NO_ANIMATION
			&& player.getInteracting() == null
			&& location.equals(lastLocation);
		lastLocation = location;

		String active = null;
		for (AfkActivity activity : activities)
		{
			active = activity.detect(client, player, config);
			if (active != null)
			{
				break;
			}
		}
		tracker.tick(active, idle, config.alertDelay());
		if (config.logoutWarning() && logoutSoon())
		{
			tracker.alert("Logout");
		}
		if (log.isDebugEnabled())
		{
			logChange(player, active);
		}
	}

	/** The game logs out on the more recent of the two, so either a key press or the mouse holds it off. */
	private boolean logoutSoon()
	{
		int idleClientTicks = Math.min(client.getKeyboardIdleTicks(), client.getMouseIdleTicks());
		return idleClientTicks >= client.getIdleTimeout() - LOGOUT_WARNING_CLIENT_TICKS;
	}

	/** For adding activities: logs the animation and target ids to match on, once per change. */
	private void logChange(Player player, String active)
	{
		Actor target = player.getInteracting();
		String debug = "anim=" + player.getAnimation() + " target="
			+ (target instanceof NPC ? target.getName() + "#" + ((NPC) target).getId() : target == null ? "none" : target.getName())
			+ " activity=" + active;
		if (!debug.equals(lastDebug))
		{
			lastDebug = debug;
			log.debug("AFK: {} phase={}", debug, tracker.phase());
		}
	}

	@Provides
	AfkSkillingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AfkSkillingConfig.class);
	}
}
