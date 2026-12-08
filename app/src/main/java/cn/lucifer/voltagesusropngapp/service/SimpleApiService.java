package cn.lucifer.voltagesusropngapp.service;

import android.content.Intent;
import android.os.Bundle;
import cn.lucifer.util.LogUtils;
import cn.lucifer.util.StrUtils;
import cn.lucifer.voltagesusropngapp.ui.MainUIControl;
import cn.lucifer.voltagesusropngapp.util.MainUIUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用单接口查询服务：承载"界面发起一次接口调用"。
 * <p>
 * 调用方通过启动参数指定动作（{@link #EXTRA_ACTION}）、请求标识（{@link #EXTRA_REQUEST_ID}）
 * 与动作自定义参数；服务在 {@code BaseAutoService} 的后台线程执行对应 {@link SimpleApiAction}，
 * 完成后通过 {@link MainUIControl#SIMPLE_API_RESULT_ACTION} 广播回传结果（成功或失败，均带请求标识）。
 * <p>
 * <b>回调保证</b>：每次已启动的查询有且仅有一次结果回调 —— {@link #doWork()} 用
 * {@code try / catch (Throwable) / finally} 包裹，异常绝不外抛。基类
 * {@code BaseAutoService.watchThreadPoolExecutor()} 没有 {@code try/finally}，一旦异常逃逸，
 * {@code stopSelf()} 与运行标志清理都会被跳过，整个应用会卡在"有任务运行中"。
 * <p>
 * 与功能任务共用运行互斥标志：任务运行中不能查询，查询中也不能启动任务（一次性查询结束后自动清理）。
 */
public class SimpleApiService extends BaseAutoService {

	public static final String SIMPLE_API_TAG = "simple_api_tag";

	public static final String SIMPLE_API_START = "simple_api_start";

	/**
	 * 动作名（{@link SimpleApiAction} 的注册键）
	 */
	public static final String EXTRA_ACTION = "simple_api.action";

	/**
	 * 请求标识，由调用方生成，结果回调原样带回
	 */
	public static final String EXTRA_REQUEST_ID = "simple_api.request_id";

	/**
	 * 动作表：动作名 → 处理逻辑。新增同类查询时在此登记，不需要新 Service
	 */
	private static final Map<String, SimpleApiAction> ACTION_MAP = new HashMap<>();

	static {
		ACTION_MAP.put(CardUpgradeFilterAction.ACTION, new CardUpgradeFilterAction());
	}

	private Intent startIntent;

	private String action;

	private long requestId;

	/**
	 * 保证结果只回调一次
	 */
	private boolean resultSent;

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		// 基类 initTask() 没有 Intent 参数，先暂存供其读取
		startIntent = intent;
		return super.onStartCommand(intent, flags, startId);
	}

	@Override
	protected String serviceName() {
		return MainUIControl.SERVICE_SIMPLE_API;
	}

	@Override
	protected String startTag() {
		return SIMPLE_API_TAG;
	}

	@Override
	protected String startValue() {
		return SIMPLE_API_START;
	}

	@Override
	protected String taskDisplayName() {
		return "数据查询";
	}

	@Override
	protected String watchingThreadName() {
		return "watchingSimpleApi";
	}

	@Override
	protected void initTask() {
		action = null == startIntent ? null : startIntent.getStringExtra(EXTRA_ACTION);
		requestId = null == startIntent ? 0L : startIntent.getLongExtra(EXTRA_REQUEST_ID, 0L);
	}

	@Override
	protected void onStopRequested() {
		// 一次性查询：没有需要中断的业务对象（HTTP 调用不可打断，结束后自行收尾）
	}

	@Override
	protected void doWork() {
		Bundle data = null;
		String message = null;
		boolean success = false;
		try {
			SimpleApiAction handler = null == action ? null : ACTION_MAP.get(action);
			if (null == handler) {
				throw new IllegalArgumentException("未知的查询动作: " + action);
			}
			data = handler.execute(getApplicationContext(), startIntent);
			success = true;
		} catch (Throwable t) {
			// 包含 HttpClient5Helper 超时返回 null 导致的 NullPointerException 等运行时异常
			message = null == t.getMessage() ? t.getClass().getSimpleName() : t.getMessage();
			LogUtils.error(StrUtils.generateMessage("数据查询失败, action={}, message={}", action, message), t);
		} finally {
			sendResultOnce(success, message, data);
		}
	}

	/**
	 * 发送结果（有且仅有一次）
	 */
	private void sendResultOnce(boolean success, String message, Bundle data) {
		if (resultSent) {
			return;
		}
		resultSent = true;
		MainUIUtils.sendSimpleApiResult(requestId, success, message, data);
	}
}
