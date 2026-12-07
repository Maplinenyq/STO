import { readFileSync, writeFileSync } from 'node:fs'
const catalog = JSON.parse(readFileSync('/home/dev/work/.build/icons.json', 'utf8')).icon_groups
const iconByName = new Map(catalog.map(g => [g[2], g]))
const RGBA = hex => { const h = hex.replace('#', ''); return Number.parseInt(h.length === 6 ? h + 'ff' : h, 16) }
const C = { ink: '#16233B', ink2: '#3A4A63', sub: '#6B7A93', muted: '#8A97AB', purple: '#6D4AFF',
  paper: '#FBF3E9', panel: '#F3E7D5', deep: '#EFE0C9', accent: '#C0490F', pInk: '#2B2118', pBody: '#4A3F33', code: '#1C1917',
  line: '#E9ECF3', cardline: '#E4E8F1' }
const ALPH = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz'
const ALPH2 = '0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ'
const enc = (v, c) => { if (v === 0) return '0'; let r = ''; while (v > 0) { r = c[v % 62] + r; v = Math.floor(v / 62) } return r }
const used = new Set()
const newKey = () => { let k; do { k = 'llm' + enc(Date.now(), ALPH) + enc(Math.floor(Math.random() * 62 ** 7), ALPH2) } while (used.has(k)); used.add(k); return k }
const ops = []
let z = 10
const base = o => ({ name: o.name ?? 'layer', zIndex: o.z ?? z++, x: o.x, y: o.y, r: o.r ?? 0, w: o.w, h: o.h, opacity: 1, isLock: false, isVisible: true, isLockAspect: false, fixPosTo: 'none', stickyOffset: null, interactions: o.interactions ?? [] })
const solid = (color, visible = true) => ({ fillIsVisible: visible, fill: 'solid', solidColor: RGBA(color) })
const noShadow = type => ({ type, shadowIsVisible: false, shadowColor: 0, offsetX: 0, offsetY: 0, blurRadius: 0, spreadRadius: 0 })
const boxShadow = (color, y = 8, blur = 24, spread = 0) => ({ type: 'box_shadow', shadowIsVisible: true, shadowColor: RGBA(color), offsetX: 0, offsetY: y, blurRadius: blur, spreadRadius: spread })
const border = (color, width = 1, visible = true) => ({ bdrIsVisible: visible, bdrColor: RGBA(color), bdrWidth: width, bdrStyle: 'solid' })
const bv = (t = true, l = true, b = true, r = true) => ({ bdrIsVisibleT: t, bdrIsVisibleL: l, bdrIsVisibleB: b, bdrIsVisibleR: r })
const anim = () => ({ aniName: 'none', aniDelay: '0s', aniDuration: '1s', aniCount: '1' })
const rtMetric = () => ({ boundingBoxTop: 0, boundingBoxHeight: 0, boundingBoxLeft: 0, boundingBoxWidth: 0 })
const emptyText = () => ({ blocks: {}, entityMap: {} })
const add = (hotAttr, sup) => { const key = newKey(); ops.push({ op: 'create', item: { key, sup, sub: [], hotAttr } }); return key }
function rtStyle(o) {
  return { fontFamily: o.family ?? 'PingFangSC', fontWeight: o.weight ?? 'regular', sizeType: 1, fontDirection: 'horizontal-tb',
    letterSpacing: o.spacing ?? 0, paraSpacing: 0, textColor: o.color ?? C.ink, italic: false, bold: false, underline: false,
    strikethrough: false, isClipText: o.clip ?? true, fontSize: o.size ?? 14, lineHeight: o.lh ?? Math.round((o.size ?? 14) * 1.45),
    padding: 0, paddingTuple: { pT: 0, pR: 0, pB: 0, pL: 0 }, verticalAlign: o.valign ?? 'center',
    horizontalAlign: o.align ?? 'left', '!lhVersion': 3, '!wbiVersion': 3 }
}
function rect(o) {
  return add({ type: 'wRect', ...base(o), animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: o.shadow ?? noShadow('box_shadow'),
    borderRadius: o.radius ?? 0, borderRadiusIsVisible: true, border: o.border ?? border('#000000', 1, false), borderVisibility: o.bv ?? bv(!!o.border),
    richTextV1: rtStyle({ size: 14 }), richTextMetric: rtMetric(), textV1: emptyText(), '!ffVersion': 1 })
}
function oval(o) {
  return add({ type: 'wOval', ...base(o), animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: o.shadow ?? noShadow('box_shadow'),
    border: o.border ?? border('#000000', 1, false), borderRadius: 0, borderRadiusIsVisible: true,
    richTextV1: rtStyle({ size: 14 }), richTextMetric: rtMetric(), textV1: emptyText(), '!ffVersion': 1 })
}
function text(o) {
  const align = o.align ?? 'left'
  return add({ type: 'wRichText', ...base({ ...o, x: align === 'left' ? o.x + o.w / 2 : o.x }), animation: anim(), richTextV1: rtStyle(o),
    richTextMetric: rtMetric(), textV1: { blocks: { b1: { text: o.text, type: 'unstyled', depth: 0, inlineStyleRanges: [], entityRanges: [], data: {} } }, entityMap: {} },
    shadow: noShadow('text_shadow'), '!liVersion': 3, '!psVersion': 3 })
}
function icon(o) {
  const g = iconByName.get(o.icon); if (!g) throw Error('icon ' + o.icon)
  const size = o.size ?? 18
  return add({ type: 'wIcon', ...base({ name: o.name ?? o.icon, x: o.x, y: o.y, w: size, h: size, z: o.z }), animation: anim(),
    fill: solid(o.color ?? C.muted), shadow: noShadow('text_shadow'), border: border('#000000', 1, false), borderRadius: 0,
    borderRadiusIsVisible: true, flip: { flipH: false, flipV: false },
    iconData: { viewBox: g[4], path: g[5], iconName: g[2], iconSize: size, iconColor: o.color ?? C.muted, svgAttr: {}, isMultiColorIcon: false } })
}
function textV0(o) {
  return { text: o.text ?? '', fontFamily: o.family ?? 'PingFangSC', fontSize: o.size ?? 14, fontWeight: o.weight ?? 'regular', bold: false,
    italic: false, textColor: RGBA(o.color ?? C.ink), textDecoration: 'normal', horizontalAlign: o.align ?? 'left',
    verticalAlign: o.valign ?? 'center', letterSpacing: 0, lineHeight: o.lh ?? Math.round((o.size ?? 14) * 1.45), padding: 0,
    paddingTuple: o.padding ?? { pT: 0, pR: 0, pB: 0, pL: 0 } }
}
function input(o) {
  return add({ type: 'wMTextInput', ...base(o), fill: solid('#FFFFFF', false), shadow: noShadow('box_shadow'), border: border('#000000', 1, false),
    borderRadius: o.radius ?? 0, borderRadiusIsVisible: true, borderVisibility: bv(false, false, false, false), textV0: textV0(o),
    textInput: { inputTypes: 'text', prefillTextColorV0: RGBA(o.prefillColor ?? C.muted), prefillTextV0: o.prefill ?? '' } })
}
function button(o) {
  return add({ type: 'wButton', ...base(o), animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: o.shadow ?? noShadow('box_shadow'),
    border: o.border ?? border('#000000', 1, false), borderRadius: o.radius ?? 16, borderRadiusIsVisible: true,
    borderVisibility: o.border ? bv(true, true, true, true) : bv(false, false, false, false), textV0: textV0(o),
    richTextV1: rtStyle({ size: o.size ?? 12, color: o.color ?? C.ink, weight: o.weight ?? 'medium', align: 'center' }),
    richTextMetric: rtMetric(), textV1: emptyText(), styleType: 'fill', stateType: 'default', '!ffVersion': 1 })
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

/* ===== 背景 ===== */
rect({ name: '背景', x: 720, y: 450, w: W, h: H, fill: solid('#F2F6FC'), z: 1 })
oval({ name: '光斑', x: 300, y: 240, w: 420, h: 420, fill: solid('#FFFFFF73'), z: 2 })
oval({ name: '光斑', x: 1180, y: 300, w: 380, h: 380, fill: solid('#C6D9F054'), z: 2 })
for (let y = 90; y <= 820; y += 160) rect({ name: '网格线', x: 720, y, w: W, h: 1, fill: solid('#2B4A7A0A'), z: 3 })

/* ===== 顶栏 ===== */
rect({ name: '顶栏', x: 720, y: 24, w: W, h: 48, fill: solid('#FFFFFF'), border: border(C.line), bv: bv(false, false, true, false), z: 10 })
text({ text: 'Java 学习入门', x: 24, y: 24, w: 140, h: 18, size: 13, weight: 'medium', color: C.ink, z: 11 })
text({ text: '需处理', x: 404, y: 24, w: 44, h: 14, size: 10.5, color: C.muted, z: 11 })
icon({ icon: 'iconPark-right', x: 442, y: 24, size: 11, color: C.muted, z: 11 })
rect({ name: '课件标签', x: 540, y: 24, w: 172, h: 32, radius: 8, fill: solid('#F2F4F9'), z: 11 })
icon({ icon: 'iconPark-book-open', x: 470, y: 24, size: 13, color: C.sub, z: 12 })
text({ text: 'Java 入门：跑通你的第一个程…', x: 484, y: 24, w: 150, h: 14, size: 10.5, color: C.ink, z: 12 })
icon({ icon: 'iconPark-close', x: 642, y: 24, size: 10, color: C.muted, z: 12 })
icon({ icon: 'iconPark-undo', x: 876, y: 24, size: 15, color: C.muted, z: 11 })
icon({ icon: 'iconPark-return', x: 906, y: 24, size: 15, color: C.muted, z: 11 })
icon({ icon: 'arcoDesign-question', x: 940, y: 24, size: 15, color: C.muted, z: 11 })
icon({ icon: 'arcoDesign-share-alt', x: 972, y: 24, size: 15, color: C.muted, z: 11 })
icon({ icon: 'iconPark-arrow-down', x: 1004, y: 24, size: 15, color: C.muted, z: 11 })
rect({ name: '学习按钮', x: 1052, y: 24, w: 72, h: 30, radius: 8, fill: solid('#F6F3FF'), z: 11 })
icon({ icon: 'iconPark-book-open', x: 1024, y: 24, size: 12, color: C.purple, z: 12 })
text({ text: '学习', x: 1044, y: 24, w: 32, h: 12, size: 11, color: C.ink2, z: 12 })
rect({ name: '编辑按钮', x: 1130, y: 24, w: 66, h: 30, radius: 8, fill: solid('#16233B'), z: 11 })
icon({ icon: 'ze-edit', x: 1104, y: 24, size: 12, color: '#FFFFFF', z: 12 })
text({ text: '编辑', x: 1122, y: 24, w: 30, h: 12, size: 11, color: '#FFFFFF', z: 12 })
icon({ icon: 'iconPark-arrow-down', x: 1180, y: 24, size: 14, color: C.muted, z: 11 })
icon({ icon: 'iconPark-more-three', x: 1212, y: 24, size: 14, color: C.muted, z: 11 })
icon({ icon: 'iconPark-picture-one', x: 1272, y: 24, size: 14, color: C.muted, z: 11 })

/* ===== 左：AI 聊天 ===== */
rect({ name: '聊天面板', x: 220, y: 474, w: 440, h: 852, fill: solid('#F6F8FC'), border: border(C.line), bv: bv(false, false, false, true), z: 10 })
rect({ name: '用户消息', x: 328, y: 82, w: 100, h: 30, radius: 14, fill: solid('#EFE9FF'), z: 11 })
text({ text: '我想学习java', x: 296, y: 82, w: 90, h: 14, size: 12, color: C.ink, z: 12 })

/* 思考行 1 */
rect({ name: '思考行', x: 200, y: 152, w: 376, h: 22, fill: solid('#FFFFFF'), border: border(C.cardline), radius: 6, z: 11 })
oval({ name: '状态点', x: 24, y: 152, w: 8, h: 8, fill: solid('#22C55E'), z: 12 })
icon({ icon: 'ze-bars', x: 42, y: 152, size: 11, color: C.sub, z: 12 })
text({ text: '已思考 · 2 个工具调用', x: 56, y: 152, w: 140, h: 12, size: 10.5, color: C.ink2, z: 12 })
text({ text: '已完成', x: 196, y: 152, w: 40, h: 10, size: 9.5, color: '#1E9E63', z: 12 })
text({ text: '8.5s', x: 344, y: 152, w: 26, h: 10, size: 9.5, color: C.muted, z: 12 })
icon({ icon: 'iconPark-right', x: 366, y: 152, size: 10, color: C.muted, z: 12 })

/* 回答卡片 */
rect({ name: '回答卡片', x: 206, y: 306, w: 388, h: 286, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
icon({ icon: 'iconPark-check-one', x: 20, y: 182, w: 12, h: 12, size: 12, color: C.sub, z: 12 })
text({ text: '已回答', x: 32, y: 182, w: 50, h: 12, size: 10.5, color: C.sub, z: 12 })
text({ text: '学 Java，你想先从哪种规模开始？', x: 26, y: 214, w: 350, h: 18, size: 13, weight: 'medium', color: C.ink, z: 12 })
rect({ name: '说明块', x: 206, y: 258, w: 368, h: 44, radius: 8, fill: solid('#F7F8FB'), z: 12 })
text({ text: 'Java 很大，先定范围我就能直接开工。下面是三个可选方向（也可以直接告诉我你的目标，比如“为了做安卓”“为了秋招”“课程作业要交”）。', x: 30, y: 258, w: 344, h: 42, size: 10.5, color: C.ink2, lh: 15, clip: false, valign: 'flex-start', z: 13 })
text({ text: 'A. 一节入门课（推荐先试）', x: 26, y: 316, w: 200, h: 16, size: 11, weight: 'semiBold', color: C.ink, z: 12 })
text({ text: '一节 8 页左右的课堂，目标是当天就能跑通自己的第一段 Java', x: 26, y: 336, w: 350, h: 16, size: 10, color: C.muted, z: 12 })
text({ text: '展开 ⌄', x: 26, y: 356, w: 60, h: 12, size: 10, color: C.purple, z: 12 })
rect({ name: '选项', x: 88, y: 400, w: 130, h: 26, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '先来一节入门课', x: 58, y: 400, w: 100, h: 12, size: 10, color: C.ink2, z: 13 })
rect({ name: '推荐标签', x: 140, y: 400, w: 28, h: 16, radius: 4, fill: solid('#6D4AFF1F'), z: 13 })
text({ text: '推荐', x: 140, y: 400, w: 28, h: 9, size: 7.5, color: C.purple, align: 'center', z: 14 })
rect({ name: '选项', x: 272, y: 400, w: 120, h: 26, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '一周系列课（7 节）', x: 250, y: 400, w: 100, h: 12, size: 10, color: C.ink2, z: 13 })
rect({ name: '选项', x: 112, y: 434, w: 160, h: 26, radius: 6, fill: solid('#F2F4F9'), z: 12 })
text({ text: '我有点基础，想攻难点', x: 76, y: 434, w: 140, h: 12, size: 10, color: C.ink2, z: 13 })

rect({ name: '用户消息', x: 340, y: 512, w: 116, h: 30, radius: 14, fill: solid('#EFE9FF'), z: 11 })
text({ text: '先来一节入门课', x: 298, y: 512, w: 108, h: 14, size: 12, color: C.ink, z: 12 })

/* 思考行 2 */
rect({ name: '思考行', x: 202, y: 570, w: 380, h: 22, fill: solid('#FFFFFF'), border: border(C.cardline), radius: 6, z: 11 })
oval({ name: '状态点', x: 24, y: 570, w: 8, h: 8, fill: solid('#22C55E'), z: 12 })
icon({ icon: 'ze-bars', x: 42, y: 570, size: 11, color: C.sub, z: 12 })
text({ text: '已思考 · 9 个工具调用', x: 56, y: 570, w: 130, h: 12, size: 10, color: C.ink2, z: 12 })
text({ text: '1 个失败', x: 186, y: 570, w: 48, h: 10, size: 9, color: '#C0490F', z: 12 })
text({ text: '第 2 步', x: 216, y: 570, w: 36, h: 10, size: 9, color: C.muted, z: 12 })
text({ text: '2m45s', x: 344, y: 570, w: 30, h: 10, size: 9.5, color: C.muted, z: 12 })
icon({ icon: 'iconPark-right', x: 368, y: 570, size: 10, color: C.muted, z: 12 })

/* 课程结果卡 */
rect({ name: '结果卡片', x: 206, y: 614, w: 388, h: 66, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
rect({ name: '封面缩略', x: 56, y: 614, w: 64, h: 46, radius: 6, fill: solid(C.paper), z: 12 })
rect({ name: '缩略代码', x: 56, y: 610, w: 44, h: 24, radius: 3, fill: solid(C.code), z: 13 })
text({ text: 'Java 入门：跑通你的第一个程序', x: 90, y: 606, w: 200, h: 14, size: 11, weight: 'medium', color: C.ink, z: 12 })
text({ text: '2 页', x: 76, y: 626, w: 50, h: 12, size: 9.5, color: C.muted, z: 12 })
text({ text: '打开 →', x: 348, y: 606, w: 56, h: 12, size: 10.5, color: C.purple, align: 'right', z: 12 })

/* 提示条 */
rect({ name: '提示条', x: 206, y: 726, w: 388, h: 74, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), z: 11 })
icon({ icon: 'antOutline-info-circle', x: 28, y: 706, size: 13, color: C.purple, z: 12 })
text({ text: '体验额度已用完，登录后可领取每日额度。', x: 42, y: 706, w: 300, h: 14, size: 10.5, weight: 'medium', color: C.ink, z: 12 })
text({ text: '当前对话和输入已保留。处理后，返回输入区继续。', x: 26, y: 730, w: 340, h: 14, size: 9.5, color: C.muted, z: 12 })

/* 输入区 */
rect({ name: '输入框', x: 220, y: 848, w: 424, h: 96, radius: 12, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
input({ name: '继续输入', x: 220, y: 828, w: 424, h: 24, radius: 12, prefill: '继续说点什么，回车发送', size: 11.5, color: C.muted, padding: { pT: 0, pR: 40, pB: 0, pL: 16 }, lh: 16, z: 12 })
icon({ icon: 'iconPark-picture-one', x: 24, y: 878, size: 14, color: C.muted, z: 12 })
icon({ icon: 'arcoDesign-at', x: 58, y: 878, size: 14, color: C.muted, z: 12 })
icon({ icon: 'arcoDesign-thunderbolt', x: 92, y: 878, size: 14, color: C.muted, z: 12 })
icon({ icon: 'iconPark-voice', x: 372, y: 878, size: 14, color: C.muted, z: 12 })
oval({ name: '发送', x: 402, y: 878, w: 30, h: 30, fill: solid('#C9B8FF'), z: 12 })
icon({ icon: 'md-send', x: 402, y: 878, size: 13, color: '#FFFFFF', z: 13 })

/* ===== 右：PPT 编辑区 ===== */
rect({ name: '编辑区背景', x: 1046, y: 480, w: 788, h: 824, radius: 12, fill: solid('#FFFFFF'), border: border(C.line), z: 10 })
/* 竖向工具条 */
rect({ name: '工具条', x: 430, y: 484, w: 44, h: 606, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0D', 4, 14), z: 11 })
const tools = ['iconPark-arrow-up', 'T', 'iconPark-picture-one', 'md-folder_special', 'ze-bar-chart-o', 'iconPark-minus', 'arcoDesign-code', 'arcoDesign-at', 'arcoDesign-translate', 'if-video-alt', 'iconPark-voice']
tools.forEach((t, i) => {
  const y = 214 + i * 46
  if (i === 1) {
    text({ text: 'T', x: 430, y, w: 14, h: 16, size: 14, weight: 'medium', color: C.ink2, align: 'center', z: 12 })
  } else if (t === 'md-folder_special') {
    icon({ icon: 'iconPark-picture-one', x: 430, y, size: 16, color: C.ink2, z: 12 })
  } else {
    icon({ icon: t === 'iconPark-minus' ? 'iconPark-minus' : t, x: 430, y, size: 16, color: C.ink2, z: 12 })
  }
})

/* PPT 画面 */
rect({ name: 'PPT 画面', x: 830, y: 306, w: 700, h: 540, radius: 6, fill: solid(C.paper), shadow: boxShadow('#3C28140D', 6, 20), z: 11 })
rect({ name: '标题块', x: 890, y: 180, w: 560, h: 68, fill: solid(C.panel), z: 12 })
rect({ name: '标题竖条', x: 494, y: 180, w: 6, h: 68, fill: solid(C.accent), z: 13 })
text({ text: '从一行代码到屏幕上的一行字', x: 512, y: 178, w: 480, h: 36, size: 26, weight: 'bold', family: 'SourceHanSansSC', color: C.pInk, z: 13 })
rect({ name: '标题下划线', x: 582, y: 214, w: 170, h: 3, fill: solid(C.accent), z: 13 })
text({ text: '今天不背语法表，先让屏幕上的东西跑起来', x: 512, y: 258, w: 320, h: 18, size: 12, weight: 'medium', color: C.pBody, z: 13 })
rect({ name: '文案分隔', x: 706, y: 258, w: 2, h: 16, fill: solid('#CDA87F'), z: 13 })
text({ text: '「先猜，猜完再跑」', x: 726, y: 258, w: 200, h: 18, size: 12, color: C.pBody, z: 13 })

rect({ name: '代码块', x: 740, y: 396, w: 264, h: 122, fill: solid(C.code), z: 13 })
text({ text: 'Java 代码', x: 566, y: 320, w: 70, h: 12, size: 9.5, color: '#D6D3D1', z: 14 })
text({ text: '// 不到十行', x: 620, y: 320, w: 80, h: 12, size: 9.5, color: '#A8A29E', z: 14 })
const code = [
  ['1', 'public class Hello {'],
  ['2', '    public static void main(String[] a) {'],
  ['3', '        System.out.println("你好");'],
  ['4', '    }'],
  ['5', '}'],
]
code.forEach(([n, line], i) => {
  const y = 344 + i * 24
  text({ text: n, x: 572, y, w: 16, h: 12, size: 9.5, family: 'Courier New', color: '#78716C', align: 'right', z: 14 })
  text({ text: line, x: 586, y, w: 220, h: 14, size: 9.5, family: 'Courier New', color: '#E7E5E4', z: 14 })
})
icon({ icon: 'iconPark-arrow-right', x: 866, y: 396, size: 22, color: C.accent, z: 13 })

rect({ name: '输出块', x: 1030, y: 396, w: 210, h: 122, fill: solid(C.panel), z: 13 })
text({ text: '屏幕输出', x: 936, y: 330, w: 90, h: 14, size: 11, weight: 'medium', color: C.pInk, z: 14 })
text({ text: '$ java Hello', x: 936, y: 356, w: 160, h: 14, size: 10, family: 'Courier New', color: '#1C1917', z: 14 })
text({ text: '你好', x: 936, y: 376, w: 160, h: 14, size: 10, family: 'Courier New', color: '#1C1917', z: 14 })
text({ text: '两者之间的距离，', x: 936, y: 400, w: 160, h: 14, size: 9.5, color: C.pBody, z: 14 })
text({ text: '就是今天要走的路', x: 936, y: 416, w: 160, h: 14, size: 9.5, color: C.pBody, z: 14 })

rect({ name: '结论条', x: 830, y: 500, w: 680, h: 30, fill: solid(C.deep), z: 13 })
text({ text: '终点线', x: 520, y: 500, w: 44, h: 12, size: 10, weight: 'semiBold', color: C.accent, z: 14 })
text({ text: '会提问 · 会判断 · 会重复的小程序', x: 564, y: 500, w: 190, h: 12, size: 10, color: C.pBody, z: 14 })
icon({ icon: 'iconPark-arrow-right', x: 782, y: 500, size: 10, color: C.accent, z: 14 })
text({ text: '知道下一步学什么', x: 794, y: 500, w: 110, h: 12, size: 10, color: C.pBody, z: 14 })
rect({ name: '结论分隔', x: 918, y: 500, w: 1, h: 10, fill: solid('#CDA87F'), z: 14 })
text({ text: '无需提前安装，课堂代码页直接改、直接看', x: 932, y: 500, w: 230, h: 12, size: 9.5, color: C.pBody, z: 14 })

/* 页码 */
text({ text: '1 / 2', x: 426, y: 546, w: 40, h: 12, size: 10, color: C.muted, z: 12 })
rect({ name: '悬浮工具条', x: 966, y: 549, w: 268, h: 26, radius: 13, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0D', 4, 14), z: 12 })
;['iconPark-plus', 'iconPark-voice', 'iconPark-left', 'iconPark-picture-one', 'iconPark-right', 'antOutline-user', 'arcoDesign-message'].forEach((ic, i) => {
  icon({ icon: ic, x: 862 + i * 36, y: 549, size: 12, color: C.sub, z: 13 })
})
icon({ icon: 'arcoDesign-thunderbolt', x: 1380, y: 549, size: 13, color: C.ink2, z: 12 })

/* 讲稿轨道 */
rect({ name: '轨道分隔线', x: 1046, y: 596, w: 780, h: 1, fill: solid('#E7EBF3'), z: 11 })
for (const cx of [936, 1160, 1384]) {
  oval({ name: '轨道节点', x: cx, y: 596, w: 8, h: 8, fill: solid('#8A93A8'), z: 12 })
  icon({ icon: 'arcoDesign-thunderbolt', x: cx + 22, y: 596, size: 13, color: C.ink2, z: 12 })
}
text({ text: '01', x: 960, y: 596, w: 24, h: 12, size: 9, color: C.muted, z: 12 })
text({ text: '02', x: 1210, y: 596, w: 24, h: 12, size: 9, color: C.muted, z: 12 })

/* 讲稿卡 */
const cards = [
  { x: 344, label: '聚光', sub: '→ 文本 · 从一…', w: 220 },
  { x: 600, label: '已配音', text: '大家好，欢迎来到今天的编程课。今天我们要探讨的主题是：从一行代码到屏幕上的一行字。', w: 220 },
  { x: 856, label: '聚光', sub: '→ 文本 · 今天…', w: 220 },
  { x: 1112, label: '已配音', text: '今天我们不背枯燥的语法表，而是先让屏幕跑起来。我们的核心原则是：先猜，猜完再跑。', w: 220 },
]
for (const c of cards) {
  rect({ name: '讲稿卡', x: c.x, y: 700, w: c.w, h: 180, radius: 10, fill: solid('#FFFFFF'), border: border(C.cardline), shadow: boxShadow('#16233B0A', 4, 14), z: 11 })
  rect({ name: '拖动把手', x: c.x - c.w / 2 + 16, y: 628, w: 22, h: 22, radius: 6, fill: solid('#F3F4F8'), z: 12 })
  rect({ name: '把手线', x: c.x - c.w / 2 + 16, y: 624, w: 10, h: 1, fill: solid('#B9BECB'), z: 13 })
  rect({ name: '把手线', x: c.x - c.w / 2 + 16, y: 630, w: 10, h: 1, fill: solid('#B9BECB'), z: 13 })
  if (c.text) {
    icon({ icon: 'iconPark-acoustic', x: c.x - c.w / 2 + 18, y: 646, size: 11, color: '#1E9E63', z: 12 })
    text({ text: '已配音', x: c.x - c.w / 2 + 30, y: 646, w: 46, h: 10, size: 8.5, color: '#1E9E63', z: 12 })
    icon({ icon: 'ze-play', x: c.x + c.w / 2 - 18, y: 646, size: 12, color: C.sub, z: 12 })
    text({ text: c.text, x: c.x - c.w / 2 + 16, y: 680, w: c.w - 32, h: 80, size: 9, color: C.ink2, lh: 14, clip: false, valign: 'flex-start', z: 12 })
  } else {
    text({ text: c.label, x: c.x - c.w / 2 + 16, y: 660, w: c.w - 32, h: 14, size: 10, weight: 'medium', color: C.ink2, z: 12 })
    text({ text: c.sub, x: c.x - c.w / 2 + 16, y: 678, w: c.w - 32, h: 12, size: 8.5, color: C.muted, z: 12 })
  }
}

for (const op of ops) if (op.op === 'create' && op.item.sup !== PAGE) op.item.sup = canvasKey
for (const op of ops) {
  const a = op.item?.hotAttr
  if (!a) continue
  if (['wOval', 'wIcon', 'wRichText'].includes(a.type)) delete a.borderVisibility
  if (['wIcon', 'wRichText'].includes(a.type) && a.shadow) delete a.shadow.spreadRadius
}
const warnings = [
  '新增“AI 聊天 + PPT + 可编辑讲稿”课堂页：左侧聊天（含思考行、选项、结果卡、额度提示、输入区），右上 PPT 画面与竖向工具条，右下讲稿卡片轨道。',
  '聊天内容、代码与讲稿均为示例文案；头像与封面未接图片资源。',
  '选项、发送、工具条与讲稿卡为占位，尚未绑定交互。',
]
writeFileSync('/home/dev/work/.build/plan8.json', JSON.stringify({ mode: 'update', reason: '新增 AI 聊天 + PPT + 可编辑讲稿课堂页', operations: ops, warnings }, null, 1))
console.log('ops', ops.length, canvasKey)
