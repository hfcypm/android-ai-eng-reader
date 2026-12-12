/**
 * DesignTokens.kt — 「Native」设计体系统一 Token（core:designsystem）
 *
 * 职责：整套界面唯一的取值来源（single source of truth）。所有颜色、圆角、
 * 间距、字阶、玻璃/阴影与动效参数以本文件为权威定义；XML 资源
 * （res/values/colors.xml、dimens.xml 中的 native_* 项）是同名镜像，
 * 供布局/主题引用，两处取值必须一致（见 DESIGN.md）。
 *
 * 风格要点（详见仓库根目录 DESIGN.md）：
 *  1. 暖白画布 #F6F6F4 + 顶部冷雾 + 一团暖光晕，绝不平涂；
 *  2. 内容装进磨砂玻璃面板：24/26/28dp 大圆角、0.5dp 白色亮边、唯一柔和投影；
 *  3. 全局只有一个暖琥珀色调（tint），浅色同族 glow 只做光和主按钮底色；
 *  4. 数字是主角：96/64/36sp 中等字重，灰色单位缀于基线；
 *  5. 导航悬浮：玻璃圆钮、胶囊、带灰色选中丸的玻璃标签栏。
 */
package com.hfcypm.reader.core.designsystem.tokens

/** 「Native」设计体系全部 Token。 */
object DesignTokens {

    /**
     * 颜色 Token（ARGB）。[Light] 用于浅色模式，[Dark] 用于深色模式。
     * 命名与 DESIGN.md §2 一一对应：canvas/well/hairline/ink 系列、
     * tint（琥珀）/glow（光晕）/mist（冷雾）/glass（玻璃）/rim（亮边）。
     */
    object Color {
        /** 浅色模式。 */
        object Light {
            const val CANVAS = 0xFFF6F6F4L       // 暖白画布（页面底色，不用纯白/冷灰）
            const val SURFACE = 0xFFFBFBFAL      // 玻璃面板在画布上的读色（对话框/弹层）
            const val WELL = 0xFFECECE9L         // 沉底填充：分段轨道、选中丸、进度槽
            const val HAIRLINE = 0xFFDCDCD8L     // 0.5dp 行分隔线、1dp 图表基线
            const val INK = 0xFF111113L          // 主文字：数字、标题、行标题
            const val INK_2 = 0xFF6E6E73L        // 次文字：眉题、单位、副行、说明
            const val INK_3 = 0xFFB4B4B9L        // 三级：箭头、历史行图标、虚线
            const val TINT = 0xFFB4791FL         // 琥珀色调（唯一彩色，小剂量）
            const val GLOW = 0xFFF2C97AL         // 浅琥珀：光晕/面积填充/主按钮底
            const val MIST = 0xFFDCE5EBL         // 顶部冷雾渐变
            const val MIST_WARM = 0xFFF3EFE8L    // 英雄屏渐变中段（暖雾）
            const val GLASS = 0xB8FFFFFFL        // 玻璃面板 = 白 72%
            const val GLASS_CLEAR = 0x80FFFFFFL  // 清玻璃 = 白 50%（英雄屏首面板）
            const val RIM = 0xFFFFFFFFL          // 面板 0.5dp 亮边（上 95% → 下 25%）
            const val SHADOW = 0x12111113L       // 唯一投影色 rgba(17,17,19,0.07)
            const val ERROR = 0xFFC2452DL        // 语义错误（仅 15sp 文字/18sp 图标）
            const val SUCCESS = 0xFF3F7D58L      // 语义成功（同上）
        }

        /** 深色模式。 */
        object Dark {
            const val CANVAS = 0xFF0B0B0DL
            const val SURFACE = 0xFF2C2C30L
            const val WELL = 0xFF2A2A2EL
            const val HAIRLINE = 0xFF303034L
            const val INK = 0xFFF5F5F7L
            const val INK_2 = 0xFF98989FL
            const val INK_3 = 0xFF4A4A50L
            const val TINT = 0xFFE9B45CL
            const val GLOW = 0xFFF3CB84L
            const val MIST = 0xFF141A20L
            const val MIST_WARM = 0xFF1A2126L
            const val GLASS = 0x992C2C30L        // 玻璃 = #2C2C30 60%
            const val GLASS_CLEAR = 0x662C2C30L  // 清玻璃 40%
            const val RIM = 0x2EFFFFFFL          // 白 18%
            const val SHADOW = 0x00111113L       // 深色下投影消失，靠亮边造深度
            const val ERROR = 0xFFE06A50L
            const val SUCCESS = 0xFF5FA97CL
        }
    }

    /**
     * 圆角 Token（dp）。硬规则：8 与 24 之间没有档位，
     * 不允许 12/16dp 的"卡片圆角"。
     */
    object Radius {
        const val RIBBON = 8f          // 缩略带、行内小图
        const val PROGRESS_TRACK = 4f  // 进度槽
        const val TILE = 24f           // 瓷砖、单行面板、快捷操作
        const val PANEL = 26f          // 列表面板
        const val HERO_PANEL = 28f     // 英雄/图表面板、底部弹层
        const val CAPSULE = 9999f      // 按钮/胶囊/分段控件/标签栏
    }

    /** 间距 Token（dp），对应 DESIGN.md §5 间距系统。 */
    object Spacing {
        const val PAGE_HERO = 20f      // 英雄/详情屏页边距
        const val PAGE_LIST = 16f      // 大标题屏页边距
        const val PANEL_GAP = 14f      // 面板之间
        const val PANEL_GAP_TIGHT = 12f // 英雄面板与其下单行面板
        const val PANEL_PAD = 18f      // 面板内边距
        const val ROW = 54f            // 单行列表行高
        const val ROW_TWO_LINE = 66f   // 双行列表行高
        const val ROW_ICON_COL = 30f   // 行图标列宽
        const val ROW_HAIRLINE_INSET = 60f // 行分隔线左缩进
        const val TAB_BAR_HEIGHT = 62f // 悬浮标签栏高度
        const val TOOLBAR_CIRCLE = 44f // 工具栏玻璃圆钮
        const val PRIMARY_BUTTON = 50f // 主按钮高度
    }

    /**
     * 字阶 Token（sp，pt 按 1:1 映射）。字重用 [Weight] 常量
     * （Typeface 中等/半粗/常规）；负字距只用于数字与拉丁文。
     */
    object Type {
        const val HERO_FIGURE = 96f    // 英雄数字（每屏至多一个）
        const val HERO_UNIT = 38f      // 英雄单位（≈数字的 40%）
        const val PANEL_FIGURE = 64f   // 面板数字（单位 26f）
        const val TILE_FIGURE = 36f    // 瓷砖数字（单位 17f）
        const val LARGE_TITLE = 34f    // 大标题
        const val KEY_WORD = 26f       // 面板关键词
        const val STATEMENT = 20f      // 数字下的说明句
        const val ROW_TITLE = 17f      // 行标题/正文/行值
        const val EYEBROW = 17f        // 眉题
        const val LABEL = 15f          // 面板眉题/分区标签/副行
        const val STAMP_VALUE = 17f    // 印记值
        const val STAMP_LABEL = 13f    // 印记标签/图表标注
        const val CAPTION = 12f        // 图注/坐标
        const val TAB_LABEL = 10f      // 标签栏文字

        /** 字重（与 Typeface 常量对应）。 */
        object Weight {
            const val REGULAR = 400
            const val MEDIUM = 500     // 数字专用，禁止 700+
            const val SEMIBOLD = 600
            const val BOLD = 700       // 仅大标题
        }
    }

    /**
     * 玻璃与深度 Token。玻璃 = 模糊 + 72% 白 + 0.5dp 亮边 +
     * 唯一柔和投影；深色下去投影、留亮边。
     */
    object Glass {
        const val BLUR_RADIUS = 24f        // 背景模糊半径（dp）
        const val RIM_WIDTH = 0.5f         // 亮边宽度（dp）
        const val RIM_ALPHA_TOP = 0.95f    // 亮边顶透明度
        const val RIM_ALPHA_BOTTOM = 0.25f // 亮边底透明度
        const val SHADOW_RADIUS = 30f      // 投影模糊半径
        const val SHADOW_OFFSET_Y = 10f    // 投影纵向偏移
        const val SHADOW_ALPHA = 0.07f     // 投影透明度（唯一投影）
        const val RAISED_CHIP_ALPHA = 0.08f // 选中分段小投影透明度
    }

    /** 动效 Token（ms / 缩放），系统弹簧曲线。 */
    object Motion {
        const val PANEL_RISE_DURATION = 300L   // 面板淡入上浮 8dp
        const val FIGURE_COUNT_DURATION = 400L // 数字滚动
        const val TAB_PILL_SLIDE = 250L        // 选中丸滑动
        const val PRESS_SCALE = 0.97f          // 按压缩放
        const val PRESS_ALPHA = 0.7f           // 按压透明度
        const val GLOW_BREATH_DURATION = 2000L // 光晕呼吸周期
    }
}
