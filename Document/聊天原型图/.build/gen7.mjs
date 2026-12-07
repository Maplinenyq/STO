import { readFileSync, writeFileSync } from 'node:fs'
const catalog = JSON.parse(readFileSync('/home/dev/work/.build/icons.json', 'utf8')).icon_groups
const iconByName = new Map(catalog.map(g => [g[2], g]))
const RGBA = hex => { const h = hex.replace('#', ''); return Number.parseInt(h.length === 6 ? h + 'ff' : h, 16) }
const C = { ink: '#16233B', ink2: '#3A4A63', sub: '#6B7A93', muted: '#8A97AB', purple: '#6D4AFF',
  paper: '#FBF6EC', panel: '#F1E7D6', deep: '#E9DCC7', accent: '#C0490F', pInk: '#2B2118', pBody: '#4A3F33', code: '#1C1917' }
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
const boxShadow = (color, y = 10, blur = 28, spread = 0) => ({ type: 'box_shadow', shadowIsVisible: true, shadowColor: RGBA(color), offsetX: 0, offsetY: y, blurRadius: blur, spreadRadius: spread })
const border = (color, width = 1, visible = true) => ({ bdrIsVisible: visible, bdrColor: RGBA(color), bdrWidth: width, bdrStyle: 'solid' })
const bv = (t = true, l = true, b = true, r = true) => ({ bdrIsVisibleT: t, bdrIsVisibleL: l, bdrIsVisibleB: b, bdrIsVisibleR: r })
const anim = () => ({ aniName: 'none', aniDelay: '0s', aniDuration: '1s', aniCount: '1' })
const rtMetric = () => ({ boundingBoxTop: 0, boundingBoxHeight: 0, boundingBoxLeft: 0, boundingBoxWidth: 0 })
const emptyText = () => ({ blocks: {}, entityMap: {} })
const add = (hotAttr, sup) => { const key = newKey(); ops.push({ op: 'create', item: { key, sup, sub: [], hotAttr } }); return key }
function rtStyle(o) {
  return { fontFamily: o.family ?? 'PingFangSC', fontWeight: o.weight ?? 'regular', sizeType: 1, fontDirection: 'horizontal-tb',
    letterSpacing: o.spacing ?? 0, paraSpacing: 0, textColor: o.color ?? C.ink, italic: false, bold: false, underline: false,
    strikethrough: false, isClipText: o.clip ?? true, fontSize: o.size ?? 14, lineHeight: o.lh ?? Math.round((o.size ?? 14) * 1.4),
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
    verticalAlign: o.valign ?? 'center', letterSpacing: 0, lineHeight: o.lh ?? Math.round((o.size ?? 14) * 1.4), padding: 0,
    paddingTuple: o.padding ?? { pT: 0, pR: 0, pB: 0, pL: 0 } }
}
function input(o) {
  return add({ type: 'wMTextInput', ...base(o), fill: solid('#FFFFFF', false), shadow: noShadow('box_shadow'), border: border('#000000', 1, false),
    borderRadius: o.radius ?? 0, borderRadiusIsVisible: true, borderVisibility: bv(false, false, false, false), textV0: textV0(o),
    textInput: { inputTypes: 'text', prefillTextColorV0: RGBA(o.prefillColor ?? C.muted), prefillTextV0: o.prefill ?? '' } })
}
function button(o) {
  return add({ type: 'wButton', ...base(o), animation: anim(), fill: o.fill ?? solid('#FFFFFF'), shadow: o.shadow ?? noShadow('box_shadow'),
    border: o.border ?? border('#000000', 1, false), borderRadius: o.radius ?? 18, borderRadiusIsVisible: true,
    borderVisibility: o.border ? bv(true, true, true, true) : bv(false, false, false, false), textV0: textV0(o),
    richTextV1: rtStyle({ size: o.size ?? 13, color: o.color ?? C.ink, weight: o.weight ?? 'medium', align: 'center' }),
    richTextMetric: rtMetric(), textV1: emptyText(), styleType: 'fill', stateType: 'default', '!ffVersion': 1 })
}

const PAGE = 'rbpVcXcDDMA2mck9A'
const W = 1440, H = 900
const canvasKey = newKey()
ops.push({ op: 'create', item: { key: canvasKey, sup: PAGE, sub: [], hotAttr: {
  type: 'rResCanvas', name: '我的课程', zIndex: 1, x: 5200, y: 450, r: 0, w: W, h: H, device: 'customize',
  isLock: false, isVisible: true, isLockAspect: false, orientation: 'landscape', isClipContent: true,
  stickyHeaderHeight: 0, stickyFooterHeight: 0, interactions: [], asOverlay: false,
  layoutGrid: { isGridLayout: false, gridSize: 10, isRowLayout: false, rowHeight: 20, rowGutter: 10, isColLayout: false, colCount: 10, colGutter: 10 },
  alignH: [], alignV: [], order: 1, borderVisibility: bv(false, false, false, false), fill: solid('#FFFFFF', false),
  borderRadius: 0, borderRadiusIsVisible: true, border: border('#000000', 1, false), shadow: noShadow('box_shadow'),
} } })
ops.push({ op: 'update', item: { key: PAGE, hotAttr: { defaultCanvasKey: canvasKey, deviceW: W, deviceH: H } } })

/* 背景：沿用首页外框质感 */
rect({ name: '背景', x: 720, y: 450, w: W, h: H, fill: solid('#F2F6FC'), z: 1 })
oval({ name: '光斑', x: 300, y: 240, w: 420, h: 420, fill: solid('#FFFFFF73'), z: 2 })
oval({ name: '光斑', x: 1180, y: 300, w: 380, h: 380, fill: solid('#C6D9F054'), z: 2 })
oval({ name: '光斑', x: 700, y: 690, w: 400, h: 400, fill: solid('#FFFFFF40'), z: 2 })
for (let x = 80; x <= 1360; x += 160) rect({ name: '网格线', x, y: 450, w: 1, h: H, fill: solid('#2B4A7A0A'), z: 3 })
for (let y = 80; y <= 820; y += 160) rect({ name: '网格线', x: 720, y, w: W, h: 1, fill: solid('#2B4A7A0A'), z: 3 })

/* 标题行 */
text({ text: '我的课程', x: 208, y: 70, w: 200, h: 40, size: 30, weight: 'bold', family: 'SourceHanSansSC', color: C.ink, z: 10 })

/* 搜索 + 操作按钮 */
rect({ name: '搜索框', x: 890, y: 70, w: 296, h: 40, radius: 20, fill: solid('#FFFFFFCC'), shadow: boxShadow('#16233B0C', 4, 14), z: 10 })
icon({ icon: 'ze-search', x: 760, y: 70, size: 17, color: C.muted, z: 11 })
input({ name: '搜索我的课程', x: 890, y: 70, w: 296, h: 40, radius: 20, prefill: '搜索我的课程', size: 13, color: C.muted, padding: { pT: 0, pR: 20, pB: 0, pL: 40 }, lh: 18, z: 11 })
button({ name: '导入课堂按钮', x: 1116, y: 70, w: 114, h: 40, radius: 20, fill: solid('#FFFFFFCC'), shadow: boxShadow('#16233B0C', 4, 14), text: '导入课堂', size: 13, color: C.ink, z: 10 })
icon({ icon: 'iconPark-arrow-up', x: 1072, y: 70, size: 15, color: C.ink2, z: 11 })
button({ name: '新建文件夹按钮', x: 1274, y: 70, w: 116, h: 40, radius: 20, fill: solid('#FFFFFFCC'), shadow: boxShadow('#16233B0C', 4, 14), text: '新建文件夹', size: 13, color: C.ink, z: 10 })
icon({ icon: 'md-folder_special', x: 1230, y: 70, size: 15, color: C.ink2, z: 11 })

/* 课程卡片 1 */
rect({ name: '课程封面 1', x: 314, y: 186, w: 300, h: 134, radius: 14, fill: solid(C.paper), shadow: boxShadow('#3C28140D', 6, 18), z: 10 })
rect({ name: '封面标签', x: 222, y: 130, w: 62, h: 16, radius: 8, fill: solid('#6D4AFF1F'), z: 11 })
text({ text: '精品入门课', x: 222, y: 130, w: 62, h: 9, size: 7.5, color: C.purple, align: 'center', z: 12 })
text({ text: 'STO 是什么', x: 178, y: 152, w: 160, h: 16, size: 12, weight: 'semiBold', color: C.pInk, z: 11 })
text({ text: '输入一个主题，几分钟后，得到一节可用的课', x: 178, y: 168, w: 150, h: 30, size: 8, color: C.pBody, lh: 11, clip: false, valign: 'flex-start', z: 11 })
rect({ name: '能力标签', x: 202, y: 196, w: 76, h: 15, radius: 7, fill: solid('#FFFFFFB3'), z: 11 })
text({ text: '一节完整的课', x: 202, y: 196, w: 68, h: 9, size: 7, color: C.pBody, align: 'center', z: 12 })
rect({ name: '能力标签', x: 282, y: 196, w: 76, h: 15, radius: 7, fill: solid('#FFFFFFB3'), z: 11 })
text({ text: '讲课的 AI 老师', x: 282, y: 196, w: 68, h: 9, size: 7, color: C.pBody, align: 'center', z: 12 })
rect({ name: '能力标签', x: 202, y: 214, w: 76, h: 15, radius: 7, fill: solid('#FFFFFFB3'), z: 11 })
text({ text: '一键接入 AI 同学', x: 202, y: 214, w: 72, h: 9, size: 6.6, color: C.pBody, align: 'center', z: 12 })
rect({ name: '能力标签', x: 282, y: 214, w: 76, h: 15, radius: 7, fill: solid('#FFFFFFB3'), z: 11 })
text({ text: '告别反复做课件', x: 282, y: 214, w: 68, h: 9, size: 6.8, color: C.pBody, align: 'center', z: 12 })
text({ text: '煮饭上的这节课，就是这个思路做出来的。', x: 178, y: 240, w: 160, h: 12, size: 7, color: C.accent, z: 11 })
rect({ name: '封面插画', x: 404, y: 176, w: 96, h: 84, radius: 10, fill: solid('#FFFFFFA6'), z: 11 })
oval({ name: '插画头像', x: 386, y: 158, w: 32, h: 32, fill: solid('#C9B8FF'), z: 12 })
icon({ icon: 'iconPark-robot-one', x: 386, y: 158, size: 17, color: '#FFFFFF', z: 13 })
oval({ name: '插画头像', x: 420, y: 176, w: 26, h: 26, fill: solid('#FFD3A8'), z: 12 })
icon({ icon: 'antOutline-user', x: 420, y: 176, size: 13, color: '#C0490F', z: 13 })
rect({ name: '插画白板', x: 408, y: 148, w: 74, h: 46, radius: 6, fill: solid('#FFFFFFCC'), border: border('#E9DCC7'), z: 11 })
rect({ name: '插画图块', x: 400, y: 148, w: 36, h: 6, radius: 3, fill: solid('#B9A7FF'), z: 12 })
rect({ name: '插画图块', x: 400, y: 160, w: 26, h: 5, radius: 2.5, fill: solid('#FFC9A3'), z: 12 })
rect({ name: '插画图块', x: 400, y: 170, w: 32, h: 5, radius: 2.5, fill: solid('#A8D5BA'), z: 12 })

text({ text: '5 分钟学会用 STO', x: 336, y: 270, w: 260, h: 22, size: 15, weight: 'medium', color: C.ink, z: 11 })
icon({ icon: 'ze-gem-o', x: 216, y: 269, size: 14, color: C.ink, z: 11 })
text({ text: '7 页 · 2026/11/26', x: 216, y: 300, w: 200, h: 18, size: 12, color: C.muted, z: 11 })

/* 课程卡片 2 */
rect({ name: '课程封面 2', x: 706, y: 186, w: 300, h: 134, radius: 14, fill: solid(C.paper), shadow: boxShadow('#3C28140D', 6, 18), z: 10 })
text({ text: '从一行代码到屏幕上的一行字', x: 570, y: 128, w: 220, h: 14, size: 10, weight: 'semiBold', color: C.pInk, z: 11 })
text({ text: '今天不背语法表，先让屏幕上的东西跑起来', x: 570, y: 144, w: 200, h: 11, size: 6.6, color: C.pBody, z: 11 })
rect({ name: '缩略代码', x: 642, y: 172, w: 128, h: 62, radius: 3, fill: solid(C.code), z: 11 })
text({ text: 'public class Hello {', x: 646, y: 160, w: 110, h: 8, size: 6, family: 'Courier New', color: '#E7E5E4', z: 12 })
text({ text: '  System.out.println(', x: 646, y: 172, w: 110, h: 8, size: 6, family: 'Courier New', color: '#E7E5E4', z: 12 })
text({ text: '    "你好");', x: 646, y: 184, w: 110, h: 8, size: 6, family: 'Courier New', color: '#E7E5E4', z: 12 })
text({ text: '}', x: 646, y: 196, w: 110, h: 8, size: 6, family: 'Courier New', color: '#E7E5E4', z: 12 })
rect({ name: '缩略输出', x: 756, y: 176, w: 88, h: 54, radius: 3, fill: solid(C.panel), z: 11 })
text({ text: '$ java Hello', x: 760, y: 160, w: 90, h: 8, size: 6, family: 'Courier New', color: '#1C1917', z: 12 })
text({ text: '你好', x: 760, y: 172, w: 90, h: 8, size: 6, family: 'Courier New', color: '#1C1917', z: 12 })
rect({ name: '缩略结论条', x: 706, y: 216, w: 268, h: 14, radius: 2, fill: solid(C.deep), z: 11 })
text({ text: '终点线  会提问 · 会判断 · 会重复的小程序', x: 716, y: 216, w: 240, h: 8, size: 5.6, color: C.pBody, z: 12 })

text({ text: 'Java 入门：跑通你的第一个程序', x: 726, y: 270, w: 300, h: 22, size: 15, weight: 'medium', color: C.ink, z: 11 })
text({ text: '2 页 · 2026/12/2', x: 608, y: 300, w: 200, h: 18, size: 12, color: C.muted, z: 11 })

for (const op of ops) if (op.op === 'create' && op.item.sup !== PAGE) op.item.sup = canvasKey
for (const op of ops) {
  const a = op.item?.hotAttr
  if (!a) continue
  if (['wOval', 'wIcon', 'wRichText'].includes(a.type)) delete a.borderVisibility
  if (['wIcon', 'wRichText'].includes(a.type) && a.shadow) delete a.shadow.spreadRadius
}
const warnings = [
  '新增“我的课程”页：标题 + 搜索/导入课堂/新建文件夹 + 两张课程卡片（封面缩略 + 名称 + 页数与日期），背景沿用首页浅色网格外框。',
  '卡片封面为简化缩略图（用形状、代码块与图标合成），未接真实封面图片资源；课程名称与日期为示例数据。',
  '搜索框可输入，导入课堂 / 新建文件夹 / 卡片为占位，尚未绑定跳转。',
]
writeFileSync('/home/dev/work/.build/plan7.json', JSON.stringify({ mode: 'update', reason: '新增“我的课程”页', operations: ops, warnings }, null, 1))
console.log('ops', ops.length, canvasKey)
