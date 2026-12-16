/**
 * World of Zuul 的校园地图、玩家状态和命令行交互。
 *
 * <p>{@link cn.edu.whut.sept.zuul.Game} 创建地图并注册命令。
 * {@link cn.edu.whut.sept.zuul.Parser} 和帮助列表共用
 * {@link cn.edu.whut.sept.zuul.CommandWords}，执行命令时按名称查找对应的
 * {@link cn.edu.whut.sept.zuul.CommandHandler}。
 *
 * <p>{@link cn.edu.whut.sept.zuul.Room} 保存出口和房间里的物品。
 * 每个 {@link cn.edu.whut.sept.zuul.Player} 单独记录当前位置、来路和背包。
 * 拾取成功后，物品从房间移入背包。沿原路返回时，背包内容不随位置回退。
 */
package cn.edu.whut.sept.zuul;
