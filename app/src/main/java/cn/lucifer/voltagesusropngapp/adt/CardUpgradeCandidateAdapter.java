package cn.lucifer.voltagesusropngapp.adt;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;
import cn.lucifer.voltage.sus.card.CardUpgradeCandidate;
import cn.lucifer.voltage.sus.dict.CardRareEnum;
import cn.lucifer.voltagesusropngapp.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 可升阶候选列表适配器：一行一张卡（选择框 + card_id + 卡名 + 稀有度 + 状态）。
 * <p>
 * 勾选状态由页面维护的 {@code selectedCardIds} 持有；整行点击由 {@code ListView} 的
 * item 点击回调处理（行内 {@code CheckBox} 不接收点击与焦点）。
 */
public class CardUpgradeCandidateAdapter extends BaseAdapter {

	protected final Context context;

	protected final List<CardUpgradeCandidate> candidates = new ArrayList<>();

	/**
	 * 已勾选的 {@code card_id}，由页面持有并修改
	 */
	protected final Set<Integer> selectedCardIds;

	public CardUpgradeCandidateAdapter(Context context, Set<Integer> selectedCardIds) {
		this.context = context;
		this.selectedCardIds = selectedCardIds;
	}

	/**
	 * 替换数据并刷新
	 */
	public void setCandidates(List<CardUpgradeCandidate> newCandidates) {
		candidates.clear();
		if (null != newCandidates) {
			candidates.addAll(newCandidates);
		}
		notifyDataSetChanged();
	}

	@Override
	public int getCount() {
		return candidates.size();
	}

	@Override
	public CardUpgradeCandidate getItem(int position) {
		return candidates.get(position);
	}

	@Override
	public long getItemId(int position) {
		return candidates.get(position).cardId;
	}

	@Override
	public View getView(int position, View convertView, ViewGroup parent) {
		View rowView = convertView;
		if (null == rowView) {
			rowView = LayoutInflater.from(context).inflate(R.layout.item_card_upgrade_candidate, parent, false);
		}

		CardUpgradeCandidate candidate = candidates.get(position);

		CheckBox checkBox = rowView.findViewById(R.id.check_candidate);
		TextView textCardId = rowView.findViewById(R.id.text_candidate_card_id);
		TextView textName = rowView.findViewById(R.id.text_candidate_name);
		TextView textRare = rowView.findViewById(R.id.text_candidate_rare);
		TextView textStatus = rowView.findViewById(R.id.text_candidate_status);

		checkBox.setChecked(selectedCardIds.contains(candidate.cardId));
		textCardId.setText(String.valueOf(candidate.cardId));
		textName.setText(candidate.name);

		CardRareEnum rare = CardRareEnum.of(candidate.rare);
		textRare.setText(null == rare ? String.valueOf(candidate.rare) : rare.getRareName());
		textStatus.setText(statusOf(candidate));

		return rowView;
	}

	/**
	 * 状态文案：育成×N / 升阶×N / 育成+升阶
	 */
	private String statusOf(CardUpgradeCandidate candidate) {
		if (candidate.levelOneCount > 0 && candidate.maxLevelCount > 0) {
			return context.getString(R.string.filter_status_both);
		}
		if (candidate.levelOneCount > 0) {
			return context.getString(R.string.filter_status_level_one, candidate.levelOneCount);
		}
		return context.getString(R.string.filter_status_max_level, candidate.maxLevelCount);
	}
}
