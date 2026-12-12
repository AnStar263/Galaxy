package galaxy.content;

import arc.files.*;
import mindustry.*;

/**
 * 开发模式开关。
 *
 * <p>只有开启时 {@link GalaxyDevBlocks} 中的工具方块才会被实例化并注册进游戏；
 * 关闭时它们完全不存在，玩家既看不到也造不出来。</p>
 *
 * <p>任一条件满足即视为开启：</p>
 * <ol>
 *     <li>JVM 参数 {@code -Dgalaxy.dev=true}</li>
 *     <li>环境变量 {@code GALAXY_DEV=1} 或 {@code GALAXY_DEV=true}</li>
 *     <li>游戏数据目录下存在 {@code galaxy-dev.flag} 文件（Windows 为
 *     {@code %APPDATA%\Mindustry\galaxy-dev.flag}）</li>
 * </ol>
 *
 * <p>开关在内容加载阶段读取一次，改完需要重启游戏。</p>
 */
public final class GalaxyDev{
    /** 数据目录下用于开启开发模式的标记文件。 */
    public static final String FLAG_FILE = "galaxy-dev.flag";

    private static Boolean cached;

    private GalaxyDev(){
    }

    public static boolean enabled(){
        if(cached == null){
            cached = detect();
        }
        return cached;
    }

    /** 清空缓存，便于测试或热重载时重新判断。 */
    public static void reset(){
        cached = null;
    }

    private static boolean detect(){
        if(truthy(System.getProperty("galaxy.dev"))) return true;
        if(truthy(System.getenv("GALAXY_DEV"))) return true;

        Fi flag = flagFile();
        return flag != null && flag.exists();
    }

    private static Fi flagFile(){
        try{
            return Vars.dataDirectory == null ? null : Vars.dataDirectory.child(FLAG_FILE);
        }catch(Throwable ignored){
            return null;
        }
    }

    private static boolean truthy(String value){
        return value != null && (value.equalsIgnoreCase("true") || value.equals("1"));
    }
}
