package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.game.objects.GamePool;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.swing.RealmComponentOptionChooser;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkGuild extends QuestReward {
	
	public static final String GUILD_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_GUILD = "_choose_guild";
	public static final String RANDOM_GUILD = "_rnd_guild";
	public static final String REMOVE = "_rmv_mrk";
	
	public QuestRewardMarkGuild(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> guilds;
		if (charactersClearingOnly()) {
			TileLocation current = character.getCurrentLocation();
			if (!current.isInClearing()) return;
			guilds = new ArrayList<>();
			for (RealmComponent rc : current.clearing.getClearingComponents()) {
				if (rc.isGuild()) {
					guilds.add(rc.getGameObject());
				}
			}
		} else if (charactersTileOnly()) {
			TileLocation current = character.getCurrentLocation();
			guilds = new ArrayList<>();
			for (ClearingDetail cl : current.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isGuild()) {
						guilds.add(rc.getGameObject());
					}
				}
			}
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			guilds = pool.find(RealmComponent.GUILD);
		}
		String regex = getGuildRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allGuilds = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:guilds) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				if (randomGuild() || chooseGuild()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allGuilds.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allGuilds.size() == 0) return;
		if (chooseGuild()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one guild to mark:",false);
			chooser.addGameObjects(allGuilds,false);
			chooser.setVisible(true);
			RealmComponent selectedGuild = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedGuild.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedGuild.getGameObject(),questId);
			}
		}
		if (randomGuild()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allGuilds.get(RandomNumber.getRandom(allGuilds.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allGuilds.get(RandomNumber.getRandom(allGuilds.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomGuild() || chooseGuild()) {
			StringBuffer sb = new StringBuffer();
			if (randomGuild()) {
				sb.append("Mark a random guild");
			} else {
				sb.append("Mark a guild");
			}
			if (charactersClearingOnly()) {
				sb.append(" in current clearing");
			}
			if (charactersTileOnly()) {
				sb.append(" in current tile");
			}
			sb.append(".");
			return sb.toString();
		}
		StringBuffer sb = new StringBuffer();
		sb.append("Mark all guilds");
		if (charactersClearingOnly()) {
			sb.append(" in current clearing");
		}
		if (charactersTileOnly()) {
			sb.append(" in current tile");
		}
		sb.append(" matching the name: "+getGuildRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkGuild;
	}
	
	public String getGuildRegEx() {
		return getString(GUILD_REGEX);
	}
	
	private Boolean charactersClearingOnly() {
		return getBoolean(CHARACTERS_CLEARING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseGuild() {
		return getBoolean(CHOOSE_GUILD);
	}
	
	private Boolean randomGuild() {
		return getBoolean(RANDOM_GUILD);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
}