package cn.lucifer.voltagesusropngapp.service;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import cn.lucifer.voltage.sus.api.BaseApi;
import cn.lucifer.voltage.sus.auto.CardUpgradeFilter;
import cn.lucifer.voltage.sus.auto.OverrideSettingsCallback;
import cn.lucifer.voltage.sus.card.CardUpgradeCandidate;
import cn.lucifer.voltagesusropngapp.util.AppSettings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 动作：可升阶卡牌筛选。
 * <p>
 * 读取启动 Intent 中的人物 / 类型 / 稀有度（{@code int[]}），调用库层 {@link CardUpgradeFilter}
 * 查询一次进阶界面，返回候选列表（{@code ArrayList<CardUpgradeCandidate>}，可序列化）。
 */
public class CardUpgradeFilterAction implements SimpleApiAction {

	/**
	 * 动作名（注册到 {@link SimpleApiService} 的动作表）
	 */
	public static final String ACTION = "card_upgrade_filter";

	public static final String EXTRA_CHARA_IDS = "filter.chara_ids";

	public static final String EXTRA_TYPES = "filter.types";

	public static final String EXTRA_RARES = "filter.rares";

	/**
	 * 结果数据键：{@code ArrayList<CardUpgradeCandidate>}
	 */
	public static final String RESULT_CANDIDATES = "filter.candidates";

	@Override
	public Bundle execute(final Context context, Intent startIntent) throws Exception {
		Set<Integer> charaIds = toSet(startIntent.getIntArrayExtra(EXTRA_CHARA_IDS));
		Set<Integer> types = toSet(startIntent.getIntArrayExtra(EXTRA_TYPES));
		Set<Integer> rares = toSet(startIntent.getIntArrayExtra(EXTRA_RARES));

		CardUpgradeFilter filter = new CardUpgradeFilter();
		filter.setOverrideSettings(new OverrideSettingsCallback() {
			@Override
			public void overrideSettings(BaseApi api) {
				AppSettings.applyOverrideSettings(context, api);
			}
		});

		List<CardUpgradeCandidate> candidates = filter.query(charaIds, types, rares);
		Bundle data = new Bundle();
		data.putSerializable(RESULT_CANDIDATES, new ArrayList<>(candidates));
		return data;
	}

	private static Set<Integer> toSet(int[] values) {
		Set<Integer> set = new HashSet<>();
		if (null != values) {
			for (int value : values) {
				set.add(value);
			}
		}
		return set;
	}
}
