package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.Hashtable;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.TileComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.quest.QuestLocation;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardEnchantTile extends QuestReward {
	
	public static final String UNENCHANT = "_unenc";
	public static final String CHARACTERS_TILE = "_en_ch_tile";
	public static final String LOCATION = "_loc";
	public static final String AFFECT_LOCATION = "_affect_loc";
	
	public static final String NONE = "None";
	public static final String RANDOM_TILE = "Random tile";
	public static final String ALL_TILES = "All tiles";
	
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	
	public QuestRewardEnchantTile(GameObject go) {
		super(go);
	}

	@Override
	public void processReward(JFrame frame, CharacterWrapper character) {
		String questId = getParentQuest().getGameObject().getStringId();
		if (enchantCharactersTile()) {
			TileComponent tile = character.getCurrentLocation().tile;
			boolean validTarget = true;
			if (requiresMark() && !Quest.GameObjectHasQuestMark(tile.getGameObject(), questId)) {
				validTarget = false;
			}
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(tile.getGameObject(), questId)) {
				validTarget = false;
			}
			if (validTarget) {
				setTileSide(tile);
				setMark(tile,questId);
			}
		}
		
		QuestLocation loc = getQuestLocation();
		if (loc == null || affectLocation().matches(NONE)) {
			return;
		}
		
		ArrayList<TileLocation> validLocations = new ArrayList<TileLocation>();
		ArrayList<TileComponent> validTiles = new ArrayList<TileComponent>();
		validLocations = loc.fetchAllLocations(frame, character, getGameData());
		for (TileLocation location : validLocations) {
			if (!validTiles.contains(location.tile)) {
				if (requiresMark() && !Quest.GameObjectHasQuestMark(location.tile.getGameObject(), questId)) continue;
				if (requiresNoMark() && Quest.GameObjectHasQuestMark(location.tile.getGameObject(), questId)) continue;
				validTiles.add(location.tile);
			}
		}
		if (affectLocation().matches(ALL_TILES)) {
			for (TileComponent tile : validTiles) {
				setTileSide(tile);
				setMark(tile,questId);
			}
		}
		else {
			int random = RandomNumber.getRandom(validTiles.size());
			TileComponent tile = validTiles.get(random);
			setTileSide(tile);
			setMark(tile,questId);
		}
	}
	
	private void setTileSide(TileComponent tile) {
		if (unenchant()) {
			tile.setLightSideUp();
		}
		else {
			tile.setDarkSideUp();
		}
	}
	
	private void setMark(TileComponent tile, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(tile.getGameObject(),questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(tile.getGameObject(),questId);
		}
	}
	
	@Override
	public RewardType getRewardType() {
		return RewardType.EnchantTile;
	}
	@Override
	public String getDescription() {
		StringBuffer sb = new StringBuffer();
		if (enchantCharactersTile()) {
			if (unenchant()) {
			sb.append("UnEchants the characters tile. ");
			}
			else {
				sb.append("Enchants the characters tile. "); 
			}
		}
		if (getQuestLocation() != null && !affectLocation().matches(NONE)) {
			if (affectLocation().matches(ALL_TILES)) {
				if (unenchant()) {
						sb.append("Unenchants all tiles of "+getQuestLocation().getName()+".");
					}
					else {
						sb.append("Enchants all tiles of "+getQuestLocation().getName()+".");
					}
				
			}
			else {
				if (unenchant()) {
						sb.append("Unenchants a single tile of "+getQuestLocation().getName()+".");
					}
					else {
						sb.append("Enchants a single tile of "+getQuestLocation().getName()+".");
					}
			}
		}
		
		return sb.toString();
	}
	
	private boolean unenchant() {
		return getBoolean(UNENCHANT);
	}
	private boolean enchantCharactersTile() {
		return getBoolean(CHARACTERS_TILE);
	}
	private String affectLocation() {
		return getString(AFFECT_LOCATION);
	}
	private boolean requiresMark() {
		return getBoolean(REQ_MARK);
	}
	private boolean requiresNoMark() {
		return getBoolean(REQ_NO_MARK);
	}
	private boolean addMark() {
		return getBoolean(ADD_MARK);
	}
	private boolean removeMark() {
		return getBoolean(REMOVE_MARK);
	}
	
	public void setQuestLocation(QuestLocation location) {
		setString(LOCATION,location.getGameObject().getStringId());
	}
	public QuestLocation getQuestLocation() {
		String id = getString(LOCATION);
		if (id!=null) {
			GameObject go = getGameData().getGameObject(Long.valueOf(id));
			if (go!=null) {
				return new QuestLocation(go);
			}
		}
		return null;
	}
	public void updateIds(Hashtable<Long, GameObject> lookup) {
		updateIdsForKey(lookup,LOCATION);
	}
}