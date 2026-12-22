package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.game.objects.GamePool;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.swing.RealmComponentOptionChooser;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkTile extends QuestReward {
	
	public static final String TILE_REGEX = "_regex";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_TILE = "_choose_tile";
	public static final String RANDOM_TILE = "_rnd_tile";
	public static final String REMOVE = "_rmv_mrk";
	
	public QuestRewardMarkTile(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> tiles;
		if (charactersTileOnly()) {
			tiles = new ArrayList<>();
			tiles.add(character.getCurrentLocation().tile.getGameObject());
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			tiles = pool.find("tile");
		}
		String regex = getTileRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allTiles = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:tiles) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				if (randomTile() || chooseTile()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allTiles.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allTiles.size() == 0) return;
		if (chooseTile()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one tile to mark:",false);
			chooser.addGameObjects(allTiles,false);
			chooser.setVisible(true);
			RealmComponent selectedTile = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedTile.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedTile.getGameObject(),questId);
			}
		}
		if (randomTile()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allTiles.get(RandomNumber.getRandom(allTiles.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allTiles.get(RandomNumber.getRandom(allTiles.size())),questId);
			}
		}
		if (!chooseTile() && !randomTile()) {
			for (GameObject tile : allTiles) {
				if (removeMark()) {
					Quest.GameObjectRemoveQuestMark(tile,questId);
				} else {
					Quest.GameObjectAddQuestMark(tile,questId);
				}
			}
		}
	}

	public String getDescription() {
		if (randomTile() || chooseTile()) {
			StringBuffer sb = new StringBuffer();
			if (charactersTileOnly()) {
				sb.append("Mark the current tile of the character");
			} else {
				if (randomTile()) {
					sb.append("Mark a random tile");
				} else {
					sb.append("Mark a tile");
				}
			}
			sb.append(".");
			return sb.toString();
		}
		StringBuffer sb = new StringBuffer();
		sb.append("Mark all tiles matching the name: "+getTileRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkTile;
	}
	
	public String getTileRegEx() {
		return getString(TILE_REGEX);
	}
		
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseTile() {
		return getBoolean(CHOOSE_TILE);
	}
	
	private Boolean randomTile() {
		return getBoolean(RANDOM_TILE);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
}