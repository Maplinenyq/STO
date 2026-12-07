import { readFileSync, writeFileSync } from 'node:fs'
const catalog = JSON.parse(readFileSync('/home/dev/work/.build/icons.json', 'utf8')).icon_groups
const iconByName = new Map(catalog.map(g => [g[2], g]))
const RGBA = hex => { const h = hex.replace('#', ''); return Number.parseInt(h.length === 6 ? h + 'ff' : h, 16) }
const C = { ink: '#16233B', ink2: '#3A4A63', sub: '#6B7A93', muted: '#8A97AB', purple: '#6D4AFF',
  paper: '#F7F1E6', panel: '#EFE3CE', deep: '#EADCC6', accent: '#C0490F', pInk: '#2B2118', pBody: '#4A3F33', pMuted: '#6B5D4C', code: '#1C1917' }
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
  return add({ type: 'wButton', ...base(o), animation: anim(), fill: o.fill ?? solid(C.purple), shadow: o.shadow ?? noShadow('box_shadow'),
    border: o.border ?? border('#000000', 1, false), borderRadius: o.radius ?? 17, borderRadiusIsVisible: true,
    borderVisibility: o.border ? bv(true, true, true, true) : bv(false, false, false, false), textV0: textV0(o),
    richTextV1: rtStyle({ size: o.size ?? 13, color: o.color ?? '#FFFFFF', weight: o.weight ?? 'medium', align: 'center' }),
    richTextMetric: rtMetric(), textV1: emptyText(), styleType: 'fill', stateType: 'default', '!ffVersion': 1 })
}

const PAGE = 'rbpVcXcDDMA2mck9A'
const W = 1440, H = 900
const canvasKey = newKey()
ops.push({ op: 'create', item: { key: canvasKey, sup: PAGE, sub: [], hotAttr: {
  type: 'rResCanvas', name: '课堂 - 虚拟教师直播', zIndex: 1, x: 3680, y: 450, r: 0, w: W, h: H, device: 'customize',
  isLock: false, isVisible: true, isLockAspect: false, orientation: 'landscape', isClipContent: true,
  stickyHeaderHeight: 0, stickyFooterHeight: 0, interactions: [], asOverlay: false,
  layoutGrid: { isGridLayout: false, gridSize: 10, isRowLayout: false, rowHeight: 20, rowGutter: 10, isColLayout: false, colCount: 10, colGutter: 10 },
  alignH: [], alignV: [], order: 1, borderVisibility: bv(false, false, false, false), fill: solid('#FFFFFF', false),
  borderRadius: 0, borderRadiusIsVisible: true, border: border('#000000', 1, false), shadow: noShadow('box_shadow'),
} } })
ops.push({ op: 'update', item: { key: PAGE, hotAttr: { defaultCanvasKey: canvasKey, deviceW: W, deviceH: H } } })

rect({ name: '背景', x: 720, y: 450, w: 1440, h: 900, fill: solid('#F2F6FC'), z: 1 })
oval({ name: '光斑', x: 300, y: 240, w: 420, h: 420, fill: solid('#FFFFFF73'), z: 2 })
oval({ name: '光斑', x: 1180, y: 300, w: 380, h: 380, fill: solid('#C6D9F054'), z: 2 })
oval({ name: '光斑', x: 700, y: 690, w: 400, h: 400, fill: solid('#FFFFFF40'), z: 2 })
for (let x = 80; x <= 1360; x += 160) rect({ name: '网格线', x, y: 450, w: 1, h: 900, fill: solid('#2B4A7A0A'), z: 3 })
for (let y = 80; y <= 820; y += 160) rect({ name: '网格线', x: 720, y, w: 1440, h: 1, fill: solid('#2B4A7A0A'), z: 3 })

rect({ name: '教师面板', x: 250, y: 340, w: 340, h: 560, radius: 24, fill: solid('#FFFFFFA6'), shadow: boxShadow('#16233B14', 12, 32), z: 10 })
rect({ name: '教师画面', x: 250, y: 256, w: 300, h: 352, radius: 18, fill: solid('#EDE7FF'), z: 11 })
rect({ name: 'AI 标识', x: 365, y: 96, w: 34, h: 20, radius: 10, fill: solid(C.purple), z: 12 })
text({ text: 'AI', x: 365, y: 96, w: 34, h: 11, size: 9, weight: 'semiBold', color: '#FFFFFF', align: 'center', z: 13 })
oval({ name: '教师头像', x: 250, y: 230, w: 124, h: 124, fill: solid('#FFFFFFB3'), z: 12 })
icon({ icon: 'iconPark-robot-one', x: 250, y: 230, size: 54, color: C.purple, z: 13 })
text({ text: '陈默', x: 250, y: 468, w: 200, h: 28, size: 20, weight: 'semiBold', color: C.ink, align: 'center', z: 12 })
text({ text: 'AI 虚拟教师 · 语文', x: 250, y: 496, w: 220, h: 18, size: 12, color: C.sub, align: 'center', z: 12 })
oval({ name: '在线点', x: 194, y: 524, w: 7, h: 7, fill: solid('#22C55E'), z: 12 })
text({ text: '正在讲解 · 光合作用', x: 202, y: 524, w: 130, h: 14, size: 11, color: '#1E9E63', z: 12 })
button({ name: '举手按钮', x: 198, y: 574, w: 92, h: 34, radius: 17, fill: solid('#FFFFFF'), border: border('#E7EBF5'), shadow: boxShadow('#16233B0A', 4, 12), text: '举手', size: 12.5, color: C.ink2, z: 12 })
button({ name: '提问按钮', x: 302, y: 574, w: 92, h: 34, radius: 17, fill: solid(C.purple), shadow: boxShadow('#6D4AFF33', 6, 16), text: '提问', size: 12.5, color: '#FFFFFF', z: 12 })

rect({ name: 'PPT 画面', x: 904, y: 340, w: 912, h: 560, radius: 24, fill: solid(C.paper), shadow: boxShadow('#3C28140F', 10, 30), z: 10 })
text({ text: '03', x: 1300, y: 96, w: 70, h: 44, size: 40, weight: 'bold', family: 'SourceHanSansSC', color: '#C0490F1F', align: 'right', z: 11 })
rect({ name: '标题竖条', x: 490, y: 122, w: 6, h: 70, fill: solid(C.accent), z: 11 })
text({ text: '从一行代码到屏幕上的一行字', x: 510, y: 116, w: 720, h: 40, size: 34, weight: 'bold', family: 'SourceHanSansSC', color: C.pInk, z: 11 })
text({ text: '今天不背语法表，先让屏幕上的东西跑起来', x: 510, y: 166, w: 560, h: 20, size: 13, weight: 'medium', color: C.pBody, z: 11 })

rect({ name: '代码面板', x: 710, y: 301, w: 400, h: 190, radius: 4, fill: solid(C.code), z: 11 })
text({ text: 'Java 代码', x: 530, y: 222, w: 90, h: 14, size: 11, color: '#A8A29E', z: 12 })
text({ text: '// 不到十行', x: 620, y: 222, w: 110, h: 14, size: 10.5, color: '#78716C', z: 12 })
const code = [
  ['1', 'public class Hello {'],
  ['2', '    public static void main(String[] a) {'],
  ['3', '        System.out.println("你好");'],
  ['4', '    }'],
  ['5', '}'],
]
code.forEach(([n, line], i) => {
  const y = 252 + i * 26
  text({ text: n, x: 536, y, w: 20, h: 14, size: 11, family: 'Courier New', color: '#78716C', align: 'right', z: 12 })
  text({ text: line, x: 552, y, w: 330, h: 16, size: 11, family: 'Courier New', color: '#E7E5E4', z: 12 })
})
icon({ icon: 'iconPark-arrow-right', x: 932, y: 301, size: 22, color: C.accent, z: 12 })

rect({ name: '输出面板', x: 1136, y: 302, w: 360, h: 180, radius: 4, fill: solid(C.panel), z: 11 })
text({ text: '屏幕输出', x: 976, y: 232, w: 120, h: 18, size: 13, weight: 'medium', color: C.pInk, z: 12 })
text({ text: '$ java Hello', x: 976, y: 266, w: 200, h: 16, size: 12, family: 'Courier New', color: '#1C1917', z: 12 })
text({ text: '你好', x: 976, y: 290, w: 200, h: 16, size: 12, family: 'Courier New', color: '#1C1917', z: 12 })
text({ text: '两者之间的距离，就是今天要走的路', x: 976, y: 330, w: 280, h: 34, size: 11, color: C.pMuted, lh: 16, clip: false, valign: 'flex-start', z: 12 })

rect({ name: '结论条', x: 913, y: 440, w: 806, h: 40, radius: 3, fill: solid(C.deep), z: 11 })
text({ text: '终点线', x: 526, y: 440, w: 44, h: 14, size: 10.5, weight: 'semiBold', color: C.accent, z: 12 })
text({ text: '会提问 · 会判断 · 会重复的小程序', x: 574, y: 440, w: 200, h: 14, size: 10.5, color: C.pBody, z: 12 })
icon({ icon: 'iconPark-arrow-right', x: 790, y: 440, size: 11, color: C.accent, z: 12 })
text({ text: '知道下一步学什么', x: 802, y: 440, w: 110, h: 14, size: 10.5, color: C.pBody, z: 12 })
rect({ name: '结论条分隔线', x: 930, y: 440, w: 1, h: 12, fill: solid('#CDBCA2'), z: 12 })
text({ text: '无需提前安装，课堂直接改、直接看', x: 944, y: 440, w: 220, h: 14, size: 10, color: C.pMuted, z: 12 })
text({ text: 'AI 生成讲义 · 03 / 12 · 光合作用与光反应', x: 510, y: 540, w: 400, h: 12, size: 9.5, color: '#9C8B73', z: 11 })

text({ text: '第 3 页 / 共 12 页', x: 510, y: 648, w: 160, h: 14, size: 11, color: C.sub, z: 10 })
oval({ name: '上一页', x: 1180, y: 648, w: 36, h: 36, fill: solid('#FFFFFFB3'), shadow: boxShadow('#16233B0D', 4, 14), z: 10 })
icon({ icon: 'iconPark-arrow-left', x: 1180, y: 648, size: 15, color: C.ink2, z: 11 })
oval({ name: '下一页', x: 1228, y: 648, w: 36, h: 36, fill: solid('#FFFFFFB3'), shadow: boxShadow('#16233B0D', 4, 14), z: 10 })
icon({ icon: 'iconPark-arrow-right', x: 1228, y: 648, size: 15, color: C.ink2, z: 11 })
icon({ icon: 'ze-scan', x: 1292, y: 648, size: 17, color: C.sub, z: 10 })

rect({ name: '对话面板', x: 720, y: 776, w: 1280, h: 168, radius: 24, fill: solid('#FFFFFFCC'), shadow: boxShadow('#16233B14', 12, 32), z: 10 })
oval({ name: '教师头像', x: 120, y: 726, w: 36, h: 36, fill: solid('#EDE7FF'), z: 11 })
icon({ icon: 'iconPark-robot-one', x: 120, y: 726, size: 18, color: C.purple, z: 12 })
text({ text: '陈默', x: 148, y: 710, w: 60, h: 14, size: 10.5, color: C.sub, z: 11 })
rect({ name: '对话气泡', x: 618, y: 744, w: 940, h: 40, radius: 14, fill: solid('#F5F6FA'), z: 11 })
text({ text: '我们不急着背语法表，先让屏幕上的字跑起来：这一行代码打印出的「你好」，就是今天的起点。', x: 166, y: 744, w: 880, h: 18, size: 12.5, color: '#1F2937', z: 12 })
oval({ name: '麦克风', x: 1112, y: 744, w: 34, h: 34, fill: solid('#F2F4FA'), z: 11 })
icon({ icon: 'iconPark-voice', x: 1112, y: 744, size: 16, color: C.ink2, z: 12 })
oval({ name: '更多', x: 1156, y: 744, w: 34, h: 34, fill: solid('#F2F4FA'), z: 11 })
icon({ icon: 'iconPark-more-three', x: 1156, y: 744, size: 16, color: C.ink2, z: 12 })

rect({ name: '输入框', x: 710, y: 797, w: 1124, h: 42, radius: 21, fill: solid('#F2F4FA'), z: 11 })
input({ name: '提问输入框', x: 710, y: 797, w: 1124, h: 42, radius: 21, prefill: '向陈默提问，或输入「下一页」继续…', size: 12.5, color: C.muted, padding: { pT: 0, pR: 120, pB: 0, pL: 22 }, lh: 18, z: 12 })
oval({ name: '发送按钮', x: 1300, y: 797, w: 36, h: 36, fill: solid(C.purple), shadow: boxShadow('#6D4AFF40', 6, 16), z: 12 })
icon({ icon: 'iconPark-arrow-up', x: 1300, y: 797, size: 16, color: '#FFFFFF', z: 13 })

for (const op of ops) if (op.op === 'create' && op.item.sup !== PAGE) op.item.sup = canvasKey
for (const op of ops) {
  const a = op.item?.hotAttr
  if (!a) continue
  if (['wOval', 'wIcon', 'wRichText'].includes(a.type)) delete a.borderVisibility
  if (['wIcon', 'wRichText'].includes(a.type) && a.shadow) delete a.shadow.spreadRadius
}
const warnings = [
  '课堂页改为单页上下结构：上方左侧为虚拟教师形象、右侧为 PPT 讲义，下方为对话框；沿用首页的浅色透明外框与网格背景。',
  '教师形象与头像使用圆形底色 + 图标合成（未接图片资源）；代码、输出、对话均为示例内容。',
  '举手 / 提问 / 翻页 / 发送为占位按钮，尚未绑定交互。',
]
writeFileSync('/home/dev/work/modao-proto-update-1796175800000.json', JSON.stringify({ mode: 'update', reason: '课堂页改为上下布局单页：左虚拟教师 + 右 PPT + 底部对话框', operations: ops, warnings }, null, 1))
console.log('ops', ops.length, canvasKey)
