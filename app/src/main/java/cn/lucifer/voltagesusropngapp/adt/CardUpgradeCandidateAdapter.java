package cn.lucifer.voltagesusropngapp.adt;

import android.content.Context;
import android.support.v4.content.ContextCompat;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;
import cn.lucifer.voltage.sus.card.CardUpgradeCandidate;
import cn.lucifer.voltage.sus.dict.CardRareEnum;
import cn.lucifer.voltage.sus.dict.CardTypeEnum;
import cn.lucifer.voltagesusropngapp.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 可升阶候选列表适配器：一行一张卡。
 * <p>
 * 第一行：选择框 + 属性（火 / 水 / 风）+ card_id + 卡名 + 稀有度 + 状态（{@code 育成×A} / {@code 升阶×B} /
 * {@code 育成×A 升阶×B}，只数无活动标记的可处理收集）；SR 卡任一收集带活动标记时，
 * 在状态后追加橙色 {@code event}。
 * <p>
 * 第二行（仅 SR 且解析到 UR 目标时显示）：{@code →UR 卡名 maxLevel=C}（未拥有显示 {@code 未拥有}），
 * 溢出浪费大于 0 时追加红色 {@code 溢出W}，目标带活动标记时追加橙色 {@code event}；
 * 不展示目标 card_id 与投影值。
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

	private final int eventColor;

	private final int overflowColor;

	public CardUpgradeCandidateAdapter(Context context, Set<Integer> selectedCardIds) {
		this.context = context;
		this.selectedCardIds = selectedCardIds;
		this.eventColor = ContextCompat.getColor(context, R.color.filter_event_color);
		this.overflowColor = ContextCompat.getColor(context, R.color.filter_overflow_color);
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
		TextView textType = rowView.findViewById(R.id.text_candidate_type);
		TextView textCardId = rowView.findViewById(R.id.text_candidate_card_id);
		TextView textName = rowView.findViewById(R.id.text_candidate_name);
		TextView textRare = rowView.findViewById(R.id.text_candidate_rare);
		TextView textStatus = rowView.findViewById(R.id.text_candidate_status);
		TextView textTarget = rowView.findViewById(R.id.text_candidate_target);

		checkBox.setChecked(selectedCardIds.contains(candidate.cardId));
		CardTypeEnum cardType = CardTypeEnum.findByType(candidate.type);
		textType.setText(null == cardType ? "" : cardType.getName());
		textCardId.setText(String.valueOf(candidate.cardId));
		textName.setText(candidate.name);

		CardRareEnum rare = CardRareEnum.of(candidate.rare);
		textRare.setText(null == rare ? String.valueOf(candidate.rare) : rare.getRareName());
		textStatus.setText(statusOf(candidate));

		if (candidate.hasTargetPreview) {
			textTarget.setText(targetLineOf(candidate));
			textTarget.setVisibility(View.VISIBLE);
		} else {
			textTarget.setText("");
			textTarget.setVisibility(View.GONE);
		}

		return rowView;
	}

	/**
	 * 状态文案：按非 0 项显示 育成×A / 升阶×B / 育成×A 升阶×B；带活动标记时追加橙色 event
	 */
	private CharSequence statusOf(CardUpgradeCandidate candidate) {
		StringBuilder builder = new StringBuilder();
		if (candidate.levelOneCount > 0 && candidate.maxLevelCount > 0) {
			builder.append(context.getString(R.string.filter_status_both,
					candidate.levelOneCount, candidate.maxLevelCount));
		} else if (candidate.levelOneCount > 0) {
			builder.append(context.getString(R.string.filter_status_level_one, candidate.levelOneCount));
		} else if (candidate.maxLevelCount > 0) {
			builder.append(context.getString(R.string.filter_status_max_level, candidate.maxLevelCount));
		}
		if (!candidate.hasEventCollect) {
			return builder.toString();
		}
		if (builder.length() > 0) {
			builder.append(' ');
		}
		int start = builder.length();
		builder.append(context.getString(R.string.filter_event));
		SpannableString status = new SpannableString(builder.toString());
		status.setSpan(new ForegroundColorSpan(eventColor), start, builder.length(),
				Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
		return status;
	}

	/**
	 * 目标预览文案：→UR 卡名 maxLevel=C / 未拥有 [+ 溢出W] [+ event]
	 */
	private CharSequence targetLineOf(CardUpgradeCandidate candidate) {
		SpannableStringBuilder builder = new SpannableStringBuilder();
		builder.append(context.getString(R.string.filter_target_ur,
				null == candidate.targetName ? "" : candidate.targetName));
		builder.append(' ');
		if (candidate.targetOwned) {
			builder.append(context.getString(R.string.filter_target_owned, candidate.targetCurrentCap));
		} else {
			builder.append(context.getString(R.string.filter_target_unowned));
		}
		if (candidate.targetOverflowWaste > 0) {
			appendColored(builder, context.getString(R.string.filter_overflow,
					candidate.targetOverflowWaste), overflowColor);
		}
		if (candidate.targetHasEvent) {
			appendColored(builder, context.getString(R.string.filter_event), eventColor);
		}
		return builder;
	}

	private void appendColored(SpannableStringBuilder builder, String text, int color) {
		builder.append(' ');
		int start = builder.length();
		builder.append(text);
		builder.setSpan(new ForegroundColorSpan(color), start, builder.length(),
				Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
	}
}
