import { readFileSync, writeFileSync } from 'node:fs'
const catalog = JSON.parse(readFileSync('/home/dev/work/.build/icons.json', 'utf8')).icon_groups
const iconByName = new Map(catalog.map(g => [g[2], g]))
const RGBA = hex => { const h = hex.replace('#', ''); return Number.parseInt(h.length === 6 ? h + 'ff' : h, 16) }
const C = { ink: '#16233B', ink2: '#3A4A63', sub: '#6B7A93', muted: '#8A97AB', purple: '#6D4AFF',
  paper: '#FBF3E9', panel: '#F3E7D5', deep: '#EFE0C9', accent: '#C0490F', pInk: '#2B2118', pBody: '#4A3F33', code: '#1C1917',
  line: '#E9ECF3', cardline: '#E4E8F1', chat: '#F7F9FC' }
const ALPH = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz'
const ALPH2 = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ'
const enc = (v, c) => { if (v === 0) return '0'; let r = ''; while (v > 0) { r = c[v % 62] + r; v = Math.floor(v / 62) } return r }
const used = new Set()
const newKey = () => { let k; do { k = 'llm' + enc(Date.now(), ALPH) + enc(Math.floor(Math.random() * 62 ** 7), ALPH2) } while (used.has(k)); used.add(k); return k }
const ops = []
let z = 10
const solid = (color, visible = true) => ({ fillIsVisible: visible, fill: 'solid', solidColor: RGBA(color) })
const noShadow = type => ({ type, shadowIsVisible: false, shadowColor: 0, offsetX: 0, offsetY: 0, blurRadius: 0, spreadRadius: 0 })
const boxShadow = (color, y = 8, blur = 24, spread = 0) => ({ type: 'box_shadow', shadowIsVisible: true, shadowColor: RGBA(color), offsetX: 0, offsetY: y, blurRadius: blur, spreadRadius: spread })
const border = (color, width = 1, visible = true) => ({ bdrIsVisible: visible, bdrColor: RGBA(color), bdrWidth: width, bdrStyle: 'solid' })
const bv = (t = true, l = true, b = true, r = true) => ({ bdrIsVisibleT: t, bdrIsVisibleL: l, bdrIsVisibleB: b, bdrIsVisibleR: r })
const anim = () => ({ aniName: 'none', aniDelay: '0s', aniDuration: '1s', aniCount: '1' })
const rtMetric = () => ({ boundingBoxTop: 0, boundingBoxHeight: 0, boundingBoxLeft: 0, boundingBoxWidth: 0 })
const emptyText = () => ({ blocks: {}, entityMap: {} })
const add = (hotAttr, sup) => { const key = newKey(); ops.push({ op: 'create', item: { key, sup, sub: [], hotAttr } }); return key }
const box = (left, top, w, h) => ({ x: left + w / 2, y: top + h / 2, w, h })
function rtStyle(o) {
  return { fontFamily: o.family ?? 'PingFangSC', fontWeight: o.weight ?? 'regular', sizeType: 1, fontDirection: 'horizontal-tb',
    letterSpacing: o.spacing ?? 0, paraSpacing: 0, textColor: o.color ?? C.ink, italic: false, bold: false, underline: false,
    strikethrough: false, isClipText: o.clip ?? true, fontSize: o.size ?? 13, lineHeight: o.lh ?? Math.round((o.size ?? 13) * 1.5),
    padding: 0, paddingTuple: { pT: 0, pR: 0, pB: 0, pL: 0 }, verticalAlign: o.valign ?? 'center',
    horizontalAlign: o.align ?? 'left', '!lhVersion': 3, '!wbiVersion': 3 }
}
function rect(o) {
  return add({ type: 'wRect', ...box(o.l, o.t, o.w, o.h), name: o.name ?? 'layer', zIndex: o.z ?? z++, r: 0, opacity: 1,
    isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: [],
    animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: o.shadow ?? noShadow('box_shadow'),
    borderRadius: o.radius ?? 0, borderRadiusIsVisible: true, border: o.border ?? border('#000000', 1, false),
    borderVisibility: o.bv ?? bv(!!o.border), richTextV1: rtStyle({ size: 13 }), richTextMetric: rtMetric(), textV1: emptyText(), '!ffVersion': 1 })
}
function oval(o) {
  return add({ type: 'wOval', ...box(o.l, o.t, o.w, o.h), name: o.name ?? 'oval', zIndex: o.z ?? z++, r: 0, opacity: 1,
    isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: [],
    animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: noShadow('box_shadow'),
    border: o.border ?? border('#000000', 1, false), borderRadius: 0, borderRadiusIsVisible: true,
    richTextV1: rtStyle({ size: 13 }), richTextMetric: rtMetric(), textV1: emptyText(), '!ffVersion': 1 })
}
function text(o) {
  return add({ type: 'wRichText', ...box(o.l, o.t, o.w, o.h), name: o.name ?? 'text', zIndex: o.z ?? z++, r: 0, opacity: 1,
    isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: [],
    animation: anim(), richTextV1: rtStyle(o), richTextMetric: rtMetric(),
    textV1: { blocks: { b1: { text: o.text, type: 'unstyled', depth: 0, inlineStyleRanges: [], entityRanges: [], data: {} } }, entityMap: {} },
    shadow: noShadow('text_shadow'), '!liVersion': 3, '!psVersion': 3 })
}
function icon(o) {
  const g = iconByName.get(o.icon); if (!g) throw Error('icon ' + o.icon)
  const size = o.size ?? 16
  return add({ type: 'wIcon', ...box(o.l, o.t, size, size), name: o.name ?? o.icon, zIndex: o.z ?? z++, r: 0, opacity: 1,
    isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: [],
    animation: anim(), fill: solid(o.color ?? C.muted), shadow: noShadow('text_shadow'), border: border('#000000', 1, false),
    borderRadius: 0, borderRadiusIsVisible: true, flip: { flipH: false, flipV: false },
    iconData: { viewBox: g[4], path: g[5], iconName: g[2], iconSize: size, iconColor: o.color ?? C.muted, svgAttr: {}, isMultiColorIcon: false } })
}
function textV0(o) {
  return { text: o.text ?? '', fontFamily: o.family ?? 'PingFangSC', fontSize: o.size ?? 13, fontWeight: o.weight ?? 'regular', bold: false,
    italic: false, textColor: RGBA(o.color ?? C.ink), textDecoration: 'normal', horizontalAlign: o.align ?? 'left',
    verticalAlign: o.valign ?? 'center', letterSpacing: 0, lineHeight: o.lh ?? Math.round((o.size ?? 13) * 1.5), padding: 0,
    paddingTuple: o.padding ?? { pT: 0, pR: 0, pB: 0, pL: 0 } }
}
function input(o) {
  return add({ type: 'wMTextInput', ...box(o.l, o.t, o.w, o.h), name: o.name ?? 'input', zIndex: o.z ?? z++, r: 0, opacity: 1,
    isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: [],
    fill: solid('#FFFFFF', false), shadow: noShadow('box_shadow'), border: border('#000000', 1, false),
    borderRadius: o.radius ?? 0, borderRadiusIsVisible: true, borderVisibility: bv(false, false, false, false), textV0: textV0(o),
    textInput: { inputTypes: 'text', prefillTextColorV0: RGBA(o.color ?? C.muted), prefillTextV0: o.prefill ?? '' } })
}
function smallChip(o) {
  rect({ name: o.name ?? 'chip', l: o.l, t: o.t, w: o.w, h: o.h ?? 16, radius: (o.h ?? 16) / 2, fill: solid(o.bg ?? '#F1F3F8'), z: o.z })
  text({ text: o.text, l: o.l, t: o.t, w: o.w, h: o.h ?? 16, size: o.size ?? 9, color: o.color ?? C.ink2, align: 'center', z: (o.z ?? 20) + 1 })
}

const PAGE = 'rbpVcXcDDMA2mck9A'
const W = 1440, H = 900
const canvasKey = newKey()
ops.push({ op: 'create', item: { key: canvasKey, sup: PAGE, sub: [], hotAttr: {
  type: 'rResCanvas', name: '课堂 - AI 聊天 + PPT + 可编辑讲稿', zIndex: 1, x: 6720, y: 450, r: 0, w: W, h: H, device: 'customize',
  isLock: false, isVisible: true, isLockAspect: false, orientation: 'landscape', isClipContent: true,
  stickyHeaderHeight: 0, stickyFooterHeight: 0, interactions: [], asOverlay: false,
  layoutGrid: { isGridLayout: false, gridSize: 10, isRowLayout: false, rowHeight: 20, rowGutter: 10, isColLayout: false, colCount: 10, colGutter: 10 },
  alignH: [], alignV: [], order: 1, borderVisibility: bv(false, false, false, false), fill: solid('#FFFFFF', false),
  borderRadius: 0, borderRadiusIsVisible: true, border: border('#000000', 1, false), shadow: noShadow('box_shadow'),
} } })
ops.push({ op: 'update', item: { key: PAGE, hotAttr: { defaultCanvasKey: canvasKey, deviceW: W, deviceH: H } } })

/* 底色 */
rect({ name: '背景', l: 0, t: 0, w: W, h: H, fill: solid('#F4F7FC'), z: 1 })

/* 顶栏 */
rect({ name: '顶栏', l: 0, t: 0, w: W, h: 52, fill: solid('#FFFFFF'), border: border(C.line), bv: bv(false, false, true, false), z: 10 })
text({ text: 'Java 学习入门', l: 20, t: 16, w: 140, h: 20, size: 13.5, weight: 'medium', color: C.ink, z: 11 })
text({ text: '需处理', l: 386, t: 18, w: 42, h: 16, size: 10.5, color: C.muted, z: 11 })
icon({ icon: 'iconPark-right', l: 430, t: 19, size: 13, color: C.muted, z: 11 })
rect({ name: '课件标签', l: 468, t: 10, w: 178, h: 32, radius: 8, fill: solid('#F2F4F9'), z: 11 })
icon({ icon: 'iconPark-book-open', l: 480, t: 20, size: 13, color: C.sub, z: 12 })
text({ text: 'Java 入门：跑通第一个程序', l: 498, t: 18, w: 132, h: 16, size: 10.5, color: C.ink, z: 12 })
icon({ icon: 'iconPark-close', l: 632, t: 21, size: 10, color: C.muted, z: 12 })
;['iconPark-undo', 'iconPark-return', 'arcoDesign-question', 'arcoDesign-share-alt', 'iconPark-arrow-down'].forEach((ic, i) => {
  icon({ icon: ic, l: 836 + i * 32, t: 18, size: 15, color: C.muted, z: 11 })
})
rect({ name: '学习按钮', l: 1016, t: 11, w: 74, h: 30, radius: 8, fill: solid('#F6F3FF'), z: 11 })
icon({ icon: 'iconPark-book-open', l: 1030, t: 19, size: 12, color: C.purple, z: 12 })
text({ text: '学习', l: 1050, t: 18, w: 30, h: 16, size: 11, color: C.ink2, z: 12 })
rect({ name: '编辑按钮', l: 1100, t: 11, w: 68, h: 30, radius: 8, fill: solid('#16233B'), z: 11 })
icon({ icon: 'ze-edit', l: 1112, t: 19, size: 12, color: '#FFFFFF', z: 12 })
text({ text: '编辑', l: 1132, t: 18, w: 28, h: 16, size: 11, color: '#FFFFFF', z: 12 })
icon({ icon: 'iconPark-arrow-down', l: 1188, t: 19, size: 14, color: C.muted, z: 11 })
icon({ icon: 'iconPark-more-three', l: 1224, t: 19, size: 14, color: C.muted, z: 11 })
icon({ icon: 'iconPark-picture-one', l: 1290, t: 19, size: 14, color: C.muted, z: 11 })

/* ===== 左侧聊天 ===== */
rect({ name: '聊天面板', l: 0, t: 52, w: 456, h: 848, fill: solid(C.chat), border: border(C.line), bv: bv(false, false, false, true), z: 10 })
const CL = 20, CW = 416
rect({ name: '用户消息', l: CL + CW - 116, t: 76, w: 116, h: 32, radius: 16, fill: solid('#EFE9FF'), z: 11 })
text({ text: '我想学习 Java', l: CL + CW - 108, t: 76, w: 100, h: 32, size: 12, color: C.ink, z: 12 })

/* 思考行 1 */
rect({ name: '思考行', l: CL, t: 124, w: CW, h: 26, radius: 6, fill: solid('#FFFFFF'), border: border(C.cardline), z: 11 })
oval({ name: '状态点', l: CL + 12, t: 136, w: 7, h: 7, fill: solid('#22C55E'), z: 12 })
icon({ icon: 'ze-bars', l: CL + 26, t: 131, size: 12, color: C.sub, z: 12 })
text({ text: '已思考 · 2 个工具调用', l: CL + 44, t: 126, w: 140, h: 22, size: 10.5, color: C.ink2, z: 12 })
text({ text: '已完成', l: CL + 182, t: 127, w: 40, h: 20, size: 10, color: '#1E9E63', z: 12 })
text({ text: '8.5s', l: CL + CW - 66, t: 127, w: 30, h: 20, size: 10, color: C.muted, z: 12 })
icon({ icon: 'iconPark-right', l: CL + CW - 28, t: 132, size: 11, color: C.muted, z: 12 })

/* 回答卡片 */
rect({ name: '回答卡片', l: CL, t: 164, w: CW, h: 300, radius: 12, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
icon({ icon: 'iconPark-check-one', l: CL + 16, t: 180, size: 12, color: C.sub, z: 12 })
text({ text: '已回答', l: CL + 32, t: 176, w: 60, h: 20, size: 10.5, color: C.sub, z: 12 })
text({ text: '学 Java，你想先从哪种规模开始？', l: CL + 16, t: 204, w: 380, h: 22, size: 13, weight: 'medium', color: C.ink, z: 12 })
rect({ name: '说明块', l: CL + 12, t: 234, w: CW - 24, h: 62, radius: 8, fill: solid('#F6F7FA'), z: 12 })
text({ text: 'Java 很大，先定范围我就能直接开工。下面是三个可选方向，也可以直接告诉我你的目标，比如“为了做安卓”“为了秋招”“课程作业要交”。', l: CL + 22, t: 240, w: CW - 44, h: 52, size: 10.5, color: C.ink2, lh: 15, clip: false, valign: 'flex-start', z: 13 })
text({ text: 'A. 一节入门课（推荐先试）', l: CL + 16, t: 306, w: 240, h: 20, size: 11.5, weight: 'semiBold', color: C.ink, z: 12 })
text({ text: '一节 8 页左右的课堂，当天就能跑通自己的第一段 Java', l: CL + 16, t: 330, w: 380, h: 18, size: 10, color: C.muted, z: 12 })
text({ text: '展开 ⌄', l: CL + 16, t: 352, w: 60, h: 18, size: 10, color: C.purple, z: 12 })
rect({ name: '选项', l: CL + 16, t: 378, w: 128, h: 28, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '先来一节入门课', l: CL + 24, t: 378, w: 100, h: 28, size: 10, color: C.ink2, z: 13 })
smallChip({ l: CL + 112, t: 383, w: 28, h: 18, bg: '#6D4AFF1F', color: C.purple, text: '推荐', size: 8, z: 13 })
rect({ name: '选项', l: CL + 156, t: 378, w: 148, h: 28, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '一周系列课（7 节）', l: CL + 164, t: 378, w: 132, h: 28, size: 10, color: C.ink2, z: 13 })
rect({ name: '选项', l: CL + 16, t: 414, w: 168, h: 28, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '我有点基础，想攻难点', l: CL + 24, t: 414, w: 152, h: 28, size: 10, color: C.ink2, z: 13 })

rect({ name: '用户消息', l: CL + CW - 122, t: 484, w: 122, h: 32, radius: 16, fill: solid('#EFE9FF'), z: 11 })
text({ text: '先来一节入门课', l: CL + CW - 114, t: 484, w: 106, h: 32, size: 12, color: C.ink, z: 12 })

/* 思考行 2 */
rect({ name: '思考行', l: CL, t: 532, w: CW, h: 26, radius: 6, fill: solid('#FFFFFF'), border: border(C.cardline), z: 11 })
oval({ name: '状态点', l: CL + 12, t: 544, w: 7, h: 7, fill: solid('#22C55E'), z: 12 })
icon({ icon: 'ze-bars', l: CL + 26, t: 539, size: 12, color: C.sub, z: 12 })
text({ text: '已思考 · 9 个工具调用', l: CL + 44, t: 534, w: 130, h: 22, size: 10.5, color: C.ink2, z: 12 })
text({ text: '1 个失败', l: CL + 168, t: 535, w: 50, h: 20, size: 10, color: C.accent, z: 12 })
text({ text: '第 2 步', l: CL + 214, t: 535, w: 40, h: 20, size: 10, color: C.muted, z: 12 })
text({ text: '2m45s', l: CL + CW - 70, t: 535, w: 34, h: 20, size: 10, color: C.muted, z: 12 })
icon({ icon: 'iconPark-right', l: CL + CW - 28, t: 540, size: 11, color: C.muted, z: 12 })

/* 结果卡 */
rect({ name: '结果卡片', l: CL, t: 572, w: CW, h: 72, radius: 12, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
rect({ name: '封面缩略', l: CL + 14, t: 586, w: 72, h: 44, radius: 6, fill: solid(C.paper), z: 12 })
rect({ name: '缩略代码', l: CL + 20, t: 592, w: 40, h: 26, radius: 3, fill: solid(C.code), z: 13 })
text({ text: 'Java 入门：跑通你的第一个程序', l: CL + 98, t: 586, w: 220, h: 20, size: 11, weight: 'medium', color: C.ink, z: 12 })
text({ text: '2 页 · AI 生成', l: CL + 98, t: 610, w: 160, h: 18, size: 9.5, color: C.muted, z: 12 })
text({ text: '打开 →', l: CL + CW - 74, t: 586, w: 58, h: 20, size: 10.5, color: C.purple, align: 'right', z: 12 })

/* 额度提示 */
rect({ name: '提示条', l: CL, t: 660, w: CW, h: 76, radius: 12, fill: solid('#FFFFFF'), border: border(C.cardline), z: 11 })
icon({ icon: 'antOutline-info-circle', l: CL + 14, t: 678, size: 13, color: C.purple, z: 12 })
text({ text: '体验额度已用完，登录后可领取每日额度', l: CL + 32, t: 674, w: 320, h: 20, size: 10.5, weight: 'medium', color: C.ink, z: 12 })
text({ text: '当前对话和输入已保留，处理后可继续发送。', l: CL + 14, t: 698, w: 380, h: 18, size: 9.5, color: C.muted, z: 12 })

/* 输入区 */
rect({ name: '输入框', l: CL, t: 756, w: CW, h: 120, radius: 14, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
input({ name: '继续输入', l: CL + 16, t: 772, w: CW - 32, h: 24, radius: 12, prefill: '继续说点什么，回车发送', size: 11.5, color: C.muted, padding: { pT: 0, pR: 40, pB: 0, pL: 8 }, lh: 16, z: 12 })
icon({ icon: 'iconPark-picture-one', l: CL + 18, t: 838, size: 15, color: C.muted, z: 12 })
icon({ icon: 'arcoDesign-at', l: CL + 48, t: 838, size: 15, color: C.muted, z: 12 })
icon({ icon: 'arcoDesign-thunderbolt', l: CL + 78, t: 838, size: 15, color: C.muted, z: 12 })
icon({ icon: 'iconPark-voice', l: CL + CW - 84, t: 838, size: 15, color: C.muted, z: 12 })
oval({ name: '发送', l: CL + CW - 56, t: 830, w: 34, h: 34, fill: solid('#C9B8FF'), z: 12 })
icon({ icon: 'md-send', l: CL + CW - 48, t: 839, size: 15, color: '#FFFFFF', z: 13 })

/* ===== 右侧：PPT ===== */
rect({ name: '编辑区', l: 480, t: 72, w: 936, h: 516, radius: 14, fill: solid('#FFFFFF'), border: border(C.line), z: 10 })
/* 竖向工具条 */
rect({ name: '工具条', l: 496, t: 96, w: 40, h: 468, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0D', 4, 14), z: 11 })
;['iconPark-arrow-up', 'T', 'iconPark-picture-one', 'md-folder_special', 'ze-bar-chart-o', 'iconPark-minus', 'arcoDesign-code', 'arcoDesign-at', 'arcoDesign-translate'].forEach((t, i) => {
  const ty = 116 + i * 44
  if (t === 'T') text({ text: 'T', l: 496, t: ty - 2, w: 40, h: 20, size: 15, weight: 'medium', color: C.ink2, align: 'center', z: 12 })
  else if (t === 'arcoDesign-translate') icon({ icon: t, l: 508, t: ty, size: 16, color: C.ink2, z: 12 })
  else icon({ icon: t, l: 508, t: ty, size: 16, color: C.ink2, z: 12 })
})

/* PPT 画面 820x452 */
const SL = 552, ST = 96, SW = 820, SH = 452
rect({ name: 'PPT 画面', l: SL, t: ST, w: SW, h: SH, radius: 8, fill: solid(C.paper), shadow: boxShadow('#3C28140D', 6, 20), z: 11 })
rect({ name: '标题块', l: SL + 44, t: ST + 56, w: SW - 88, h: 66, fill: solid(C.panel), z: 12 })
rect({ name: '标题竖条', l: SL + 44, t: ST + 56, w: 6, h: 66, fill: solid(C.accent), z: 13 })
text({ text: '从一行代码到屏幕上的一行字', l: SL + 66, t: ST + 62, w: 640, h: 38, size: 27, weight: 'bold', family: 'SourceHanSansSC', color: C.pInk, z: 13 })
rect({ name: '标题下划线', l: SL + 140, t: ST + 106, w: 172, h: 3, fill: solid(C.accent), z: 13 })
text({ text: '今天不背语法表，先让屏幕上的东西跑起来', l: SL + 44, t: ST + 146, w: 340, h: 22, size: 12, weight: 'medium', color: C.pBody, z: 13 })
rect({ name: '文案分隔', l: SL + 400, t: ST + 148, w: 2, h: 18, fill: solid('#CDA87F'), z: 13 })
text({ text: '「先猜，猜完再跑」', l: SL + 418, t: ST + 146, w: 200, h: 22, size: 12, color: C.pBody, z: 13 })

rect({ name: '代码块', l: SL + 44, t: ST + 196, w: 330, h: 152, fill: solid(C.code), z: 13 })
text({ text: 'Java 代码', l: SL + 56, t: ST + 204, w: 70, h: 14, size: 9.5, color: '#D6D3D1', z: 14 })
text({ text: '// 不到十行', l: SL + 118, t: ST + 204, w: 90, h: 14, size: 9.5, color: '#A8A29E', z: 14 })
const code = [
  ['1', 'public class Hello {'],
  ['2', '    public static void main(String[] a) {'],
  ['3', '        System.out.println("你好");'],
  ['4', '    }'],
  ['5', '}'],
]
code.forEach(([n, line], i) => {
  const y = ST + 228 + i * 24
  text({ text: n, l: SL + 58, t: y, w: 18, h: 14, size: 9.5, family: 'Courier New', color: '#78716C', align: 'right', z: 14 })
  text({ text: line, l: SL + 74, t: y, w: 290, h: 16, size: 9.5, family: 'Courier New', color: '#E7E5E4', z: 14 })
})
icon({ icon: 'iconPark-arrow-right', l: SL + 388, t: ST + 262, size: 22, color: C.accent, z: 13 })

rect({ name: '输出块', l: SL + 430, t: ST + 196, w: 260, h: 152, fill: solid(C.panel), z: 13 })
text({ text: '屏幕输出', l: SL + 446, t: ST + 212, w: 120, h: 18, size: 11.5, weight: 'medium', color: C.pInk, z: 14 })
text({ text: '$ java Hello', l: SL + 446, t: ST + 240, w: 180, h: 16, size: 10, family: 'Courier New', color: '#1C1917', z: 14 })
text({ text: '你好', l: SL + 446, t: ST + 262, w: 180, h: 16, size: 10, family: 'Courier New', color: '#1C1917', z: 14 })
text({ text: '两者之间的距离，', l: SL + 446, t: ST + 296, w: 200, h: 16, size: 9.5, color: C.pBody, z: 14 })
text({ text: '就是今天要走的路', l: SL + 446, t: ST + 314, w: 200, h: 16, size: 9.5, color: C.pBody, z: 14 })

rect({ name: '结论条', l: SL + 44, t: ST + 372, w: SW - 88, h: 34, fill: solid(C.deep), z: 13 })
text({ text: '终点线', l: SL + 56, t: ST + 372, w: 44, h: 34, size: 10, weight: 'semiBold', color: C.accent, z: 14 })
text({ text: '会提问 · 会判断 · 会重复的小程序', l: SL + 100, t: ST + 372, w: 200, h: 34, size: 10, color: C.pBody, z: 14 })
icon({ icon: 'iconPark-arrow-right', l: SL + 314, t: ST + 381, size: 11, color: C.accent, z: 14 })
text({ text: '知道下一步学什么', l: SL + 328, t: ST + 372, w: 120, h: 34, size: 10, color: C.pBody, z: 14 })
rect({ name: '结论分隔', l: SL + 470, t: ST + 384, w: 1, h: 10, fill: solid('#CDA87F'), z: 14 })
text({ text: '无需提前安装，课堂代码页直接改、直接看', l: SL + 484, t: ST + 372, w: 220, h: 34, size: 9.5, color: C.pBody, z: 14 })

/* 页码与翻页 */
text({ text: '1 / 2', l: 496, t: 574, w: 40, h: 16, size: 10, color: C.muted, z: 12 })
oval({ name: '翻页', l: 1258, t: 570, w: 26, h: 26, fill: solid('#F4F6FA'), z: 12 })
icon({ icon: 'iconPark-arrow-left', l: 1264, t: 576, size: 14, color: C.sub, z: 13 })
oval({ name: '翻页', l: 1290, t: 570, w: 26, h: 26, fill: solid('#F4F6FA'), z: 12 })
icon({ icon: 'iconPark-arrow-right', l: 1296, t: 576, size: 14, color: C.sub, z: 13 })
icon({ icon: 'ze-scan', l: 1338, t: 574, size: 16, color: C.ink2, z: 12 })

/* ===== 右下：可编辑讲稿 ===== */
rect({ name: '讲稿区', l: 480, t: 600, w: 936, h: 276, radius: 14, fill: solid('#FFFFFF'), border: border(C.line), z: 10 })
text({ text: '讲稿', l: 500, t: 616, w: 60, h: 20, size: 12.5, weight: 'semiBold', color: C.ink, z: 11 })
smallChip({ l: 546, t: 618, w: 52, h: 18, bg: '#F1F3F8', color: C.sub, text: '可编辑', size: 9, z: 11 })
icon({ icon: 'iconPark-plus', l: 1366, t: 618, size: 14, color: C.sub, z: 11 })

rect({ name: '轨道线', l: 504, t: 660, w: 888, h: 1, fill: solid('#E7EBF3'), z: 11 })
const cards = [
  { l: 504, w: 208, type: 'empty', label: '聚光', sub: '→ 文本 · 从一…' },
  { l: 724, w: 216, type: 'voice', text: '大家好，欢迎来到今天的编程课。今天我们要探讨的主题是：从一行代码到屏幕上的一行字。' },
  { l: 952, w: 208, type: 'empty', label: '聚光', sub: '→ 文本 · 今天…' },
  { l: 1172, w: 220, type: 'voice', text: '今天我们不背枯燥的语法表，而是先让屏幕跑起来。我们的核心原则是：先猜，猜完再跑。' },
]
for (const c of cards) {
  oval({ name: '轨道节点', l: c.l + 6, t: 657, w: 8, h: 8, fill: solid('#9AA1B2'), z: 12 })
  icon({ icon: 'arcoDesign-thunderbolt', l: c.l + 22, t: 654, size: 12, color: C.ink2, z: 12 })
  text({ text: c.type === 'voice' ? '02' : '01', l: c.l + 38, t: 652, w: 24, h: 14, size: 9, color: C.muted, z: 12 })
  rect({ name: '讲稿卡', l: c.l, t: 676, w: c.w, h: 176, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 12 })
  rect({ name: '拖动把手', l: c.l + 10, t: 686, w: 20, h: 20, radius: 6, fill: solid('#F3F4F8'), z: 13 })
  rect({ name: '把手线', l: c.l + 15, t: 693, w: 10, h: 1, fill: solid('#B9BECB'), z: 14 })
  rect({ name: '把手线', l: c.l + 15, t: 698, w: 10, h: 1, fill: solid('#B9BECB'), z: 14 })
  if (c.type === 'voice') {
    icon({ icon: 'iconPark-acoustic', l: c.l + 12, t: 718, size: 11, color: '#1E9E63', z: 13 })
    text({ text: '已配音', l: c.l + 26, t: 714, w: 48, h: 18, size: 9, color: '#1E9E63', z: 13 })
    icon({ icon: 'ze-play', l: c.l + c.w - 26, t: 718, size: 12, color: C.sub, z: 13 })
    text({ text: c.text, l: c.l + 12, t: 742, w: c.w - 24, h: 96, size: 9, color: C.ink2, lh: 15, clip: false, valign: 'flex-start', z: 13 })
  } else {
    text({ text: c.label, l: c.l + 12, t: 730, w: c.w - 24, h: 18, size: 10.5, weight: 'medium', color: C.ink2, z: 13 })
    text({ text: c.sub, l: c.l + 12, t: 752, w: c.w - 24, h: 16, size: 9, color: C.muted, z: 13 })
  }
}

for (const op of ops) if (op.op === 'create' && !['rbpVcXcDDMA2mck9A'].includes(op.item.sup)) op.item.sup = canvasKey
for (const op of ops) {
  const a = op.item?.hotAttr
  if (!a) continue
  if (['wOval', 'wIcon', 'wRichText'].includes(a.type)) delete a.borderVisibility
  if (['wIcon', 'wRichText'].includes(a.type) && a.shadow) delete a.shadow.spreadRadius
}
const warnings = [
  '课堂页按统一栅格重排：左侧聊天固定 456 宽，右侧 936 宽内分为 PPT 编辑区与讲稿区，间距统一为 16/24，避免元素互相压叠。',
  '聊天文案、代码与讲稿为示例内容；头像与封面未接图片资源。',
  '选项、发送、翻页与讲稿卡为占位，尚未绑定交互。',
]
writeFileSync('/home/dev/work/.build/plan9.json', JSON.stringify({ mode: 'update', reason: '重排课堂页版式：左聊天 + 右上 PPT + 右下讲稿', operations: ops, warnings }, null, 1))
console.log('ops', ops.length, canvasKey)
