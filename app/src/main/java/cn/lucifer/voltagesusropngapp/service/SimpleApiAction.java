package cn.lucifer.voltagesusropngapp.service;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/**
 * 通用单接口查询的一个动作。
 * <p>
 * 每个动作对应一次"界面发起一次接口调用"；由 {@link SimpleApiService} 在后台线程执行，
 * 通过启动 Intent 读取自身参数，返回的数据随成功回调交给调用方。
 */
public interface SimpleApiAction {

	/**
	 * 执行动作。
	 *
	 * @param context     用于读取全局配置
	 * @param startIntent 启动 Intent（动作参数在其中）
	 * @return 随成功回调返回的数据，可为 null
	 * @throws Exception 执行失败；Service 会转成失败回调
	 */
	Bundle execute(Context context, Intent startIntent) throws Exception;
}
