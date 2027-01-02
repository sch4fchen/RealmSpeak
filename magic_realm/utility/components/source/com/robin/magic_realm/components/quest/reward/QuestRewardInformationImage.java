package com.robin.magic_realm.components.quest.reward;

import javax.swing.ImageIcon;
import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.general.swing.ImageCache;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.quest.QuestConstants;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardInformationImage extends QuestReward {

	public static final String INFORMATION_IMAGE = QuestConstants.IMAGE;
	public static final String INFORMATION_TEXT1 = "_text1";
	public static final String INFORMATION_TEXT2 = "_text2";
	public static final String SIZE = "_size";

	public QuestRewardInformationImage(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		String iconPath = getString(INFORMATION_IMAGE);
		ImageIcon image = null;
		if (iconPath!=null) {
			image = ImageCache.getIcon(iconPath, getInt(SIZE));
		}
		Quest.showQuestMessageWithImage(frame, getParentQuest(), image, getString(INFORMATION_TEXT1), getString(INFORMATION_TEXT2), getTitleForDialog(), null);
	}

	public String getDescription() {
		return "Image: "+getString(INFORMATION_IMAGE+QuestConstants.SHORT_NAME);
	}

	public RewardType getRewardType() {
		return RewardType.InformationImage;
	}
}