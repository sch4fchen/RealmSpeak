package com.robin.magic_realm.components.quest.reward;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardInformationImage extends QuestReward {

	public static final String INFORMATION_TEXT1 = "_text1";
	public static final String INFORMATION_TEXT2 = "_text2";
	public static final String INFORMATION_IMAGE = "_image";

	public QuestRewardInformationImage(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		Quest.showQuestMessageWithImage(frame, getParentQuest(), getString(INFORMATION_TEXT1), getString(INFORMATION_TEXT2), getTitleForDialog(), null);
	}

	public String getDescription() {
		return getString(INFORMATION_IMAGE);
	}

	public RewardType getRewardType() {
		return RewardType.InformationImage;
	}
}