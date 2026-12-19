package com.linkedout.app.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * LinkedOut's own icon set.
 *
 * Deliberately not depending on androidx.compose.material:material-icons-*.
 * Those artifacts have been shifting in and out of the Compose BOM, and an app
 * whose whole point is surviving unstable upstreams should not break because a
 * Google icon library moved. Paths follow the 24dp Material grid.
 */
object LinkedOutIcons {

    val Home: ImageVector by lazy {
        build("Home", "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z")
    }

    val Person: ImageVector by lazy {
        build(
            "Person",
            "M12,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4 -4,1.79 -4,4 1.79,4 4,4z" +
                "M12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4z"
        )
    }

    val Search: ImageVector by lazy {
        build(
            "Search",
            "M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3" +
                "S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79" +
                "l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5" +
                " 14,7.01 14,9.5 11.99,14 9.5,14z"
        )
    }

    val Settings: ImageVector by lazy {
        build(
            "Settings",
            "M19.14,12.94c0.04-0.3,0.06-0.61,0.06-0.94c0-0.32-0.02-0.64-0.07-0.94l2.03-1.58c0.18-0.14,0.23-0.41,0.12-0.61 l-1.92-3.32c-0.12-0.22-0.37-0.29-0.59-0.22l-2.39,0.96c-0.5-0.38-1.03-0.7-1.62-0.94L14.4,2.81c-0.04-0.24-0.24-0.41-0.48-0.41 h-3.84c-0.24,0-0.43,0.17-0.47,0.41L9.25,5.35C8.66,5.59,8.12,5.92,7.63,6.29L5.24,5.33c-0.22-0.08-0.47,0-0.59,0.22L2.74,8.87 C2.62,9.08,2.66,9.34,2.86,9.48l2.03,1.58C4.84,11.36,4.8,11.69,4.8,12s0.02,0.64,0.07,0.94l-2.03,1.58 c-0.18,0.14-0.23,0.41-0.12,0.61l1.92,3.32c0.12,0.22,0.37,0.29,0.59,0.22l2.39-0.96c0.5,0.38,1.03,0.7,1.62,0.94l0.36,2.54 c0.05,0.24,0.24,0.41,0.48,0.41h3.84c0.24,0,0.44-0.17,0.47-0.41l0.36-2.54c0.59-0.24,1.13-0.56,1.62-0.94l2.39,0.96 c0.22,0.08,0.47,0,0.59-0.22l1.92-3.32c0.12-0.22,0.07-0.47-0.12-0.61L19.14,12.94z M12,15.6c-1.98,0-3.6-1.62-3.6-3.6 s1.62-3.6,3.6-3.6s3.6,1.62,3.6,3.6S13.98,15.6,12,15.6z"
        )
    }

    val Info: ImageVector by lazy {
        build(
            "Info",
            "M11,7h2v2h-2zM11,11h2v6h-2zM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10" +
                "S17.52,2 12,2zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z"
        )
    }

    // The failure mark. A triangle reads as "attention" at 22 dp, a circle does not. Material Symbols Rounded, fill 1
    // (width and height 24dp, viewportWidth and viewportHeight 960, path fillColor white): rounded corners.
    // https://github.com/google/material-design-icons/blob/master/symbols/android/warning/materialsymbolsrounded/warning_fill1_24px.xml
    val Warning: ImageVector by lazy {
        val pathData = "M109,840Q98,840 89,834.5Q80,829 75,820Q70,811 69.5,800.5Q69,790 75,780L445,140Q451,130 460.5,125" +
            "Q470,120 480,120Q490,120 499.5,125Q509,130 515,140L885,780Q891,790 890.5,800.5Q890,811 885,820" +
            "Q880,829 871,834.5Q862,840 851,840L109,840ZM480,720Q497,720 508.5,708.5Q520,697 520,680Q520,663 508.5,651.5" +
            "Q497,640 480,640Q463,640 451.5,651.5Q440,663 440,680Q440,697 451.5,708.5Q463,720 480,720Z" +
            "M480,600Q497,600 508.5,588.5Q520,577 520,560L520,440Q520,423 508.5,411.5Q497,400 480,400Q463,400 451.5,411.5" +
            "Q440,423 440,440L440,560Q440,577 451.5,588.5Q463,600 480,600Z"
        ImageVector.Builder("Warning", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()
    }

    // Material Symbols Rounded bookmark, fill 0, the SVG's 0 -960 grid moved down by 960.
    // https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/bookmark/materialsymbolsrounded/bookmark_24px.svg#bookmark
    val BookmarkRounded: ImageVector by lazy {
        val pathData = "m480-240-168 72q-40 17-76-6.5T200-241v-519q0-33 23.5-56.5T280-840h400q33 0 56.5 23.5T760-760v519" +
            "q0 43-36 66.5t-76 6.5l-168-72Zm0-88 200 86v-518H280v518l200-86Zm0-432H280h400-200Z"
        ImageVector.Builder("BookmarkRounded", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addGroup(translationY = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .clearGroup()
            .build()
    }

    // Material Symbols Rounded visibility_off, fill 0, the SVG's 0 -960 grid moved down by 960.
    // https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/visibility_off/materialsymbolsrounded/visibility_off_24px.svg#visibility_off
    val VisibilityOff: ImageVector by lazy {
        val pathData = "M607-627q29 29 42.5 66t9.5 76q0 15-11 25.5T622-449q-15 0-25.5-10.5T586-485q5-26-3-50t-25-41q-17-17-41-26t-51-4q-15 0-25.5-11T430-643q0-15 10.5-25.5T466-679q38-4 75 9.5t66 42.5Zm-127-93q-19 0-37 1.5t-36 5.5q-17 3-30.5-5T358-742q-5-16 3.5-31t24.5-18q23-5 46.5-7t47.5-2q137 0 250.5 72T904-534q4 8 6 16.5t2 17.5q0 9-1.5 17.5T905-466q-18 40-44.5 75T802-327q-12 11-28 9t-26-16q-10-14-8.5-30.5T753-392q24-23 44-50t35-58q-50-101-144.5-160.5T480-720Zm0 520q-134 0-245-72.5T60-463q-5-8-7.5-17.5T50-500q0-10 2-19t7-18q20-40 46.5-76.5T166-680l-83-84q-11-12-10.5-28.5T84-820q11-11 28-11t28 11l680 680q11 11 11.5 27.5T820-84q-11 11-28 11t-28-11L624-222q-35 11-71 16.5t-73 5.5ZM222-624q-29 26-53 57t-41 67q50 101 144.5 160.5T480-280q20 0 39-2.5t39-5.5l-36-38q-11 3-21 4.5t-21 1.5q-75 0-127.5-52.5T300-500q0-11 1.5-21t4.5-21l-84-82Zm319 93Zm-151 75Z"
        ImageVector.Builder("VisibilityOff", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addGroup(translationY = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .clearGroup()
            .build()
    }

    val Bell: ImageVector by lazy {
        build(
            "Bell",
            "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.9,2 2,2zM18,16v-5c0,-3.07 -1.63,-5.64 -4.5,-6.32V4" +
                "c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.64,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
        )
    }

    val Folder: ImageVector by lazy {
        build(
            "Folder",
            "M10,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0," +
                "-1.1 -0.9,-2 -2,-2h-8l-2,-2z"
        )
    }

    val Check: ImageVector by lazy {
        build(
            "Check",
            "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"
        )
    }

    val Work: ImageVector by lazy {
        build(
            "Work",
            "M20,6h-4V4c0,-1.11 -0.89,-2 -2,-2h-4C8.89,2 8,2.89 8,4v2H4c-1.11,0 -1.99,0.89 -1.99,2L2,19" +
                "c0,1.11 0.89,2 2,2h16c1.11,0 2,-0.89 2,-2V8c0,-1.11 -0.89,-2 -2,-2zM14,6h-4V4h4v2z"
        )
    }

    val ArrowBack: ImageVector by lazy {
        build("ArrowBack", "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z")
    }

    val Refresh: ImageVector by lazy {
        build(
            "Refresh",
            "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -8,8s3.57,8 8,8" +
                "c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6" +
                "s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z"
        )
    }

    val Add: ImageVector by lazy {
        build("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }

    val Delete: ImageVector by lazy {
        build(
            "Delete",
            "M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z"
        )
    }

    val ArrowUp: ImageVector by lazy {
        build("ArrowUp", "M4,12l1.41,1.41L11,7.83V20h2V7.83l5.58,5.59L20,12l-8,-8 -8,8z")
    }

    val ArrowDown: ImageVector by lazy {
        build("ArrowDown", "M20,12l-1.41,-1.41L13,16.17V4h-2v12.17l-5.58,-5.59L4,12l8,8 8,-8z")
    }

    val Close: ImageVector by lazy {
        build(
            "Close",
            "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19" +
                " 19,17.59 13.41,12z"
        )
    }

    val Paste: ImageVector by lazy {
        build(
            "Paste",
            "M19,2h-4.18C14.4,0.84 13.3,0 12,0 10.7,0 9.6,0.84 9.18,2L5,2c-1.1,0 -2,0.9 -2,2v16" +
                "c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2L21,4c0,-1.1 -0.9,-2 -2,-2zM12,2" +
                "c0.55,0 1,0.45 1,1s-0.45,1 -1,1 -1,-0.45 -1,-1 0.45,-1 1,-1zM19,20L5,20L5,4h2v3h10L17,4h2v16z"
        )
    }

    val Download: ImageVector by lazy {
        build("Download", "M19,9h-4V3H9v6H5l7,7 7,-7zM5,18v2h14v-2H5z")
    }

    val Comment: ImageVector by lazy {
        build(
            "Comment",
            "M20,2H4c-1.1,0 -1.99,0.9 -1.99,2L2,22l4,-4h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2z"
        )
    }

    val Repost: ImageVector by lazy {
        build(
            "Repost",
            "M7,7h10v3l4,-4 -4,-4v3H5v6h2V7zM17,17H7v-3l-4,4 4,4v-3h12v-6h-2v4z"
        )
    }

    val Heart: ImageVector by lazy {
        build(
            "Heart",
            "M12,21.35l-1.45,-1.32C5.4,15.36 2,12.28 2,8.5 2,5.42 4.42,3 7.5,3c1.74,0 3.41,0.81 4.5,2.09" +
                "C13.09,3.81 14.76,3 16.5,3 19.58,3 22,5.42 22,8.5c0,3.78 -3.4,6.86 -8.55,11.54L12,21.35z"
        )
    }

    val Play: ImageVector by lazy {
        build("Play", "M8,5v14l11,-7z")
    }

    val VolumeOn: ImageVector by lazy {
        build(
            "VolumeOn",
            "M3,9v6h4l5,5V4L7,9H3zM16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05" +
                "c1.48,-0.73 2.5,-2.25 2.5,-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71" +
                "s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z"
        )
    }

    val VolumeOff: ImageVector by lazy {
        build(
            "VolumeOff",
            "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v2.21l2.45,2.45c0.03,-0.2 0.05,-0.41 0.05,-0.63z" +
                "M19,12c0,0.94 -0.2,1.82 -0.54,2.64l1.51,1.51C20.63,14.91 21,13.5 21,12" +
                "c0,-4.28 -2.99,-7.86 -7,-8.77v2.06c2.89,0.86 5,3.54 5,6.71z" +
                "M4.27,3L3,4.27 7.73,9H3v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52 -1.42,0.93 -2.25,1.18" +
                "v2.06c1.38,-0.31 2.63,-0.95 3.69,-1.81L19.73,21 21,19.73l-9,-9L4.27,3z" +
                "M12,4L9.91,6.09 12,8.18V4z"
        )
    }

    val Share: ImageVector by lazy {
        build(
            "Share",
            "M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7" +
                "s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3" +
                "s-1.34,-3 -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9" +
                "c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16" +
                "c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31 2.92,-2.92" +
                "s-1.31,-2.92 -2.92,-2.92z"
        )
    }

    // Material Symbols outlined, a vector file read as it is written: <vector> width and height 24dp, viewportWidth and
    // viewportHeight 960, then its <path> with fillColor white and pathData; the Icon composable tints it.
    // https://github.com/google/material-design-icons/blob/master/symbols/android/tune/materialsymbolsoutlined/tune_24px.xml
    val Tune: ImageVector by lazy {
        val pathData = "M440,840L440,600L520,600L520,680L840,680L840,760L520,760L520,840L440,840ZM120,760L120,680L360,680" +
            "L360,760L120,760ZM280,600L280,520L120,520L120,440L280,440L280,360L360,360L360,600L280,600ZM440,520L440,440" +
            "L840,440L840,520L440,520ZM600,360L600,120L680,120L680,200L840,200L840,280L680,280L680,360L600,360Z" +
            "M120,280L120,200L520,200L520,280L120,280Z"
        ImageVector.Builder("Tune", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/chevron_right/materialsymbolsoutlined/chevron_right_24px.xml
    // (android:autoMirrored="true"; width and height 24dp, viewportWidth and viewportHeight 960, path fillColor white)
    val ChevronRight: ImageVector by lazy {
        val pathData = "M504,480L320,296L376,240L616,480L376,720L320,664L504,480Z"
        ImageVector.Builder("ChevronRight", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f, autoMirror = true)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/expand_more/materialsymbolsoutlined/expand_more_24px.xml
    // (width and height 24dp, viewportWidth and viewportHeight 960, path fillColor white)
    val ExpandMore: ImageVector by lazy {
        val pathData = "M480,615L240,375L296,319L480,503L664,319L720,375L480,615Z"
        ImageVector.Builder("ExpandMore", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/bookmark/materialsymbolsoutlined/bookmark_24px.xml
    // (width and height 24dp, viewportWidth and viewportHeight 960, path fillColor white)
    val Bookmark: ImageVector by lazy {
        val pathData = "M200,840L200,200Q200,167 223.5,143.5Q247,120 280,120L680,120Q713,120 736.5,143.5Q760,167 760,200L760,840" +
            "L480,720L200,840ZM280,718L480,632L680,718L680,200Q680,200 680,200Q680,200 680,200L280,200Q280,200 280,200" +
            "Q280,200 280,200L280,718ZM280,200L280,200Q280,200 280,200Q280,200 280,200L680,200Q680,200 680,200" +
            "Q680,200 680,200L680,200L480,200L280,200Z"
        ImageVector.Builder("Bookmark", 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()
    }

    // Ports: https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/ProfileHeader.kt#ProfileHeader
    // The profile header's icons, Material Symbols Rounded on the 960 grid, as MTGA's ProfileHeader.kt draws its own
    // (symbol, PersonAddRounded, LocationOnRounded, LinkRounded); Domain and School are LinkedIn's two more rows.
    // not ported: CalendarMonthRounded (LinkedIn's guest page has no joined date)
    private fun symbol(name: String, pathData: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, viewportWidth = 960f, viewportHeight = 960f)
            .addPath(pathData = PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.White))
            .build()

    // https://github.com/google/material-design-icons/blob/master/symbols/android/person_add/materialsymbolsrounded/person_add_24px.xml
    val PersonAddRounded: ImageVector by lazy {
        symbol(
            "PersonAdd",
            "M720,440L640,440Q623,440 611.5,428.5Q600,417 600,400Q600,383 611.5,371.5Q623,360 640,360L720,360L720,280" +
                "Q720,263 731.5,251.5Q743,240 760,240Q777,240 788.5,251.5Q800,263 800,280L800,360L880,360Q897,360 908.5,371.5" +
                "Q920,383 920,400Q920,417 908.5,428.5Q897,440 880,440L800,440L800,520Q800,537 788.5,548.5Q777,560 760,560" +
                "Q743,560 731.5,548.5Q720,537 720,520L720,440ZM360,480Q294,480 247,433Q200,386 200,320Q200,254 247,207" +
                "Q294,160 360,160Q426,160 473,207Q520,254 520,320Q520,386 473,433Q426,480 360,480ZM40,720L40,688" +
                "Q40,654 57.5,625.5Q75,597 104,582Q166,551 230,535.5Q294,520 360,520Q426,520 490,535.5Q554,551 616,582" +
                "Q645,597 662.5,625.5Q680,654 680,688L680,720Q680,753 656.5,776.5Q633,800 600,800L120,800Q87,800 63.5,776.5" +
                "Q40,753 40,720ZM120,720L600,720L600,688Q600,677 594.5,668Q589,659 580,654Q526,627 471,613.5Q416,600 360,600" +
                "Q304,600 249,613.5Q194,627 140,654Q131,659 125.5,668Q120,677 120,688L120,720ZM360,400Q393,400 416.5,376.5" +
                "Q440,353 440,320Q440,287 416.5,263.5Q393,240 360,240Q327,240 303.5,263.5Q280,287 280,320Q280,353 303.5,376.5" +
                "Q327,400 360,400Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/location_on/materialsymbolsrounded/location_on_24px.xml
    val LocationOnRounded: ImageVector by lazy {
        symbol(
            "LocationOn",
            "M480,774Q602,662 661,570.5Q720,479 720,408Q720,299 650.5,229.5Q581,160 480,160Q379,160 309.5,229.5Q240,299 240,408" +
                "Q240,479 299,570.5Q358,662 480,774ZM480,853Q466,853 452,848Q438,843 427,833Q362,773 312,716Q262,659 228.5,605.5" +
                "Q195,552 177.5,502.5Q160,453 160,408Q160,258 256.5,169Q353,80 480,80Q607,80 703.5,169Q800,258 800,408" +
                "Q800,453 782.5,502.5Q765,552 731.5,605.5Q698,659 648,716Q598,773 533,833Q522,843 508,848Q494,853 480,853Z" +
                "M480,480Q513,480 536.5,456.5Q560,433 560,400Q560,367 536.5,343.5Q513,320 480,320Q447,320 423.5,343.5" +
                "Q400,367 400,400Q400,433 423.5,456.5Q447,480 480,480Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/domain/materialsymbolsrounded/domain_24px.xml
    val DomainRounded: ImageVector by lazy {
        symbol(
            "Domain",
            "M80,760L80,200Q80,167 103.5,143.5Q127,120 160,120L400,120Q433,120 456.5,143.5Q480,167 480,200L480,280L800,280" +
                "Q833,280 856.5,303.5Q880,327 880,360L880,760Q880,793 856.5,816.5Q833,840 800,840L160,840Q127,840 103.5,816.5" +
                "Q80,793 80,760ZM160,760L240,760L240,680L160,680L160,760ZM160,600L240,600L240,520L160,520L160,600ZM160,440" +
                "L240,440L240,360L160,360L160,440ZM160,280L240,280L240,200L160,200L160,280ZM320,760L400,760L400,680L320,680" +
                "L320,760ZM320,600L400,600L400,520L320,520L320,600ZM320,440L400,440L400,360L320,360L320,440ZM320,280L400,280" +
                "L400,200L320,200L320,280ZM480,760L800,760L800,360L480,360L480,440L560,440L560,520L480,520L480,600L560,600" +
                "L560,680L480,680L480,760ZM640,520L640,440L720,440L720,520L640,520ZM640,680L640,600L720,600L720,680L640,680Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/school/materialsymbolsrounded/school_24px.xml
    val SchoolRounded: ImageVector by lazy {
        symbol(
            "School",
            "M242,711Q222,700 211,681.5Q200,663 200,640L200,448L104,395Q93,389 88,380Q83,371 83,360Q83,349 88,340Q93,331 104,325" +
                "L442,141Q451,136 460.5,133.5Q470,131 480,131Q490,131 499.5,133.5Q509,136 518,141L899,349Q909,354 914.5,363.5" +
                "Q920,373 920,384L920,640Q920,657 908.5,668.5Q897,680 880,680Q863,680 851.5,668.5Q840,657 840,640L840,404L760,448" +
                "L760,640Q760,663 749,681.5Q738,700 718,711L518,819Q509,824 499.5,826.5Q490,829 480,829Q470,829 460.5,826.5" +
                "Q450,824 442,819L242,711ZM480,508Q480,508 480,508Q480,508 480,508L754,360L480,212Q480,212 480,212Q480,212 480,212" +
                "L206,360L480,508ZM480,749Q480,749 480,749Q480,749 480,749L680,641Q680,641 680,641Q680,641 680,641L680,490" +
                "L519,579Q510,584 500,586.5Q490,589 480,589Q470,589 460,586.5Q450,584 441,579L280,490L280,641Q280,641 280,641" +
                "Q280,641 280,641L480,749Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/add_to_home_screen/materialsymbolsrounded/add_to_home_screen_24px.xml
    val AddToHomeScreenRounded: ImageVector by lazy {
        symbol(
            "AddToHomeScreen",
            "M320,920Q287,920 263.5,896.5Q240,873 240,840L240,720Q240,703 251.5,691.5Q263,680 280,680Q297,680 308.5,691.5" +
                "Q320,703 320,720L320,720L720,720L720,240L320,240L320,240Q320,257 308.5,268.5Q297,280 280,280Q263,280 251.5,268.5" +
                "Q240,257 240,240L240,120Q240,87 263.5,63.5Q287,40 320,40L720,40Q753,40 776.5,63.5Q800,87 800,120L800,840" +
                "Q800,873 776.5,896.5Q753,920 720,920L320,920ZM320,800L320,840Q320,840 320,840Q320,840 320,840L720,840" +
                "Q720,840 720,840Q720,840 720,840L720,800L320,800ZM400,456L204,652Q193,663 176,663Q159,663 148,652" +
                "Q137,641 137,624Q137,607 148,596L344,400L240,400Q223,400 211.5,388.5Q200,377 200,360Q200,343 211.5,331.5" +
                "Q223,320 240,320L440,320Q457,320 468.5,331.5Q480,343 480,360L480,560Q480,577 468.5,588.5Q457,600 440,600" +
                "Q423,600 411.5,588.5Q400,577 400,560L400,456ZM320,160L720,160L720,120Q720,120 720,120Q720,120 720,120L320,120" +
                "Q320,120 320,120Q320,120 320,120L320,160ZM320,160L320,120Q320,120 320,120Q320,120 320,120L320,120" +
                "Q320,120 320,120Q320,120 320,120L320,160L320,160ZM320,800L320,800L320,840Q320,840 320,840Q320,840 320,840" +
                "L320,840Q320,840 320,840Q320,840 320,840L320,800Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/contact_page/materialsymbolsrounded/contact_page_24px.xml
    val ContactPageRounded: ImageVector by lazy {
        symbol(
            "ContactPage",
            "M480,560Q513,560 536.5,536.5Q560,513 560,480Q560,447 536.5,423.5Q513,400 480,400Q447,400 423.5,423.5" +
                "Q400,447 400,480Q400,513 423.5,536.5Q447,560 480,560ZM320,720L640,720L640,697Q640,673 627,653Q614,633 591,623" +
                "Q565,612 537.5,606Q510,600 480,600Q450,600 422.5,606Q395,612 369,623Q346,633 333,653Q320,673 320,697L320,720Z" +
                "M720,880L240,880Q207,880 183.5,856.5Q160,833 160,800L160,160Q160,127 183.5,103.5Q207,80 240,80L527,80" +
                "Q543,80 557.5,86Q572,92 583,103L777,297Q788,308 794,322.5Q800,337 800,353L800,800Q800,833 776.5,856.5" +
                "Q753,880 720,880ZM720,800Q720,800 720,800Q720,800 720,800L720,354L526,160L240,160Q240,160 240,160" +
                "Q240,160 240,160L240,800Q240,800 240,800Q240,800 240,800L720,800ZM240,800L240,800Q240,800 240,800" +
                "Q240,800 240,800L240,160Q240,160 240,160Q240,160 240,160L240,160L240,354L240,800Q240,800 240,800" +
                "Q240,800 240,800Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/calendar_add_on/materialsymbolsrounded/calendar_add_on_24px.xml
    val CalendarAddOnRounded: ImageVector by lazy {
        symbol(
            "CalendarAddOn",
            "M680,760L600,760Q583,760 571.5,748.5Q560,737 560,720Q560,703 571.5,691.5Q583,680 600,680L680,680L680,600" +
                "Q680,583 691.5,571.5Q703,560 720,560Q737,560 748.5,571.5Q760,583 760,600L760,680L840,680Q857,680 868.5,691.5" +
                "Q880,703 880,720Q880,737 868.5,748.5Q857,760 840,760L760,760L760,840Q760,857 748.5,868.5Q737,880 720,880" +
                "Q703,880 691.5,868.5Q680,857 680,840L680,760ZM200,800Q167,800 143.5,776.5Q120,753 120,720L120,240" +
                "Q120,207 143.5,183.5Q167,160 200,160L240,160L240,120Q240,103 251.5,91.5Q263,80 280,80Q297,80 308.5,91.5" +
                "Q320,103 320,120L320,160L560,160L560,120Q560,103 571.5,91.5Q583,80 600,80Q617,80 628.5,91.5Q640,103 640,120" +
                "L640,160L680,160Q713,160 736.5,183.5Q760,207 760,240L760,440Q760,457 748.5,468.5Q737,480 720,480" +
                "Q703,480 691.5,468.5Q680,457 680,440L680,400L200,400L200,720Q200,720 200,720Q200,720 200,720L440,720" +
                "Q457,720 468.5,731.5Q480,743 480,760Q480,777 468.5,788.5Q457,800 440,800L200,800ZM200,320L680,320L680,240" +
                "Q680,240 680,240Q680,240 680,240L200,240Q200,240 200,240Q200,240 200,240L200,320ZM200,320L200,240" +
                "Q200,240 200,240Q200,240 200,240L200,240Q200,240 200,240Q200,240 200,240L200,320L200,320Z"
        )
    }

    // https://github.com/google/material-design-icons/blob/master/symbols/android/link/materialsymbolsrounded/link_24px.xml
    val LinkRounded: ImageVector by lazy {
        symbol(
            "Link",
            "M280,680Q197,680 138.5,621.5Q80,563 80,480Q80,397 138.5,338.5Q197,280 280,280L400,280Q417,280 428.5,291.5" +
                "Q440,303 440,320Q440,337 428.5,348.5Q417,360 400,360L280,360Q230,360 195,395Q160,430 160,480Q160,530 195,565" +
                "Q230,600 280,600L400,600Q417,600 428.5,611.5Q440,623 440,640Q440,657 428.5,668.5Q417,680 400,680L280,680Z" +
                "M360,520Q343,520 331.5,508.5Q320,497 320,480Q320,463 331.5,451.5Q343,440 360,440L600,440Q617,440 628.5,451.5" +
                "Q640,463 640,480Q640,497 628.5,508.5Q617,520 600,520L360,520ZM560,680Q543,680 531.5,668.5Q520,657 520,640" +
                "Q520,623 531.5,611.5Q543,600 560,600L680,600Q730,600 765,565Q800,530 800,480Q800,430 765,395Q730,360 680,360" +
                "L560,360Q543,360 531.5,348.5Q520,337 520,320Q520,303 531.5,291.5Q543,280 560,280L680,280Q763,280 821.5,338.5" +
                "Q880,397 880,480Q880,563 821.5,621.5Q763,680 680,680L560,680Z"
        )
    }

    private fun build(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = name == "ArrowBack"
        ).apply {
            addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }.build()
}
