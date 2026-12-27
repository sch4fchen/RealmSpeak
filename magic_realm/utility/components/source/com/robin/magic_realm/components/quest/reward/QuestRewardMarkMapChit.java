package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.game.objects.GamePool;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.swing.RealmComponentOptionChooser;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkMapChit extends QuestReward {
	
	public static final String CHIT_REGEX = "_regex";
	public static final String SOUND = "_sound";
	public static final String WARNING = "_warning";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_CHIT = "_choose_chit";
	public static final String RANDOM_CHIT = "_rnd_chit";
	public static final String REMOVE = "_rmv_mrk";
	
	public QuestRewardMarkMapChit(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> chits = new ArrayList<>();
		if (charactersTileOnly()) {
			TileLocation current = character.getCurrentLocation();
			for (GameObject go : current.tile.getHold()) {
				RealmComponent rc = RealmComponent.getRealmComponent(go);
				if ((soundChits() && rc.isSound()) || (warningChits() && rc.isWarning())) {
					chits.add(go);
				}
			}
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			if (soundChits()) {
				chits.addAll(pool.find(RealmComponent.SOUND));
			}
			if (warningChits()) {
				chits.addAll(pool.find(RealmComponent.WARNING));
			}
		}
		String regex = getChitRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allChits = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:chits) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				if (randomChit() || chooseChit()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allChits.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allChits.size() == 0) return;
		if (chooseChit()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one chit to mark:",false);
			chooser.addGameObjects(allChits,false);
			chooser.setVisible(true);
			RealmComponent selectedGate = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedGate.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedGate.getGameObject(),questId);
			}
		}
		if (randomChit()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allChits.get(RandomNumber.getRandom(allChits.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allChits.get(RandomNumber.getRandom(allChits.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomChit()) {
			return "Mark a random chit.";
		}
		if (chooseChit()) {
			return "Mark a chit.";
		}
		StringBuffer sb = new StringBuffer();
		sb.append("Mark all chits matching the name: "+getChitRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkMapChit;
	}
	
	public String getChitRegEx() {
		return getString(CHIT_REGEX);
	}
	
	public boolean soundChits() {
		return getBoolean(SOUND);
	}
	public boolean warningChits() {
		return getBoolean(WARNING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseChit() {
		return getBoolean(CHOOSE_CHIT);
	}
	
	private Boolean randomChit() {
		return getBoolean(RANDOM_CHIT);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
}