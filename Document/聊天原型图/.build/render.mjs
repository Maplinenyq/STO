import { readFileSync, writeFileSync } from 'node:fs'
const plan = JSON.parse(readFileSync(process.argv[2], 'utf8'))
const canvas = plan.operations.find(o => o.item?.hotAttr?.type === 'rResCanvas').item.hotAttr
const W = canvas.w, H = canvas.h
const rgba = n => `rgba(${(n >>> 24) & 255},${(n >>> 16) & 255},${(n >>> 8) & 255},${((n & 255) / 255).toFixed(3)})`
const weight = w => ({ thin: 100, extraLight: 200, light: 300, regular: 400, medium: 500, semiBold: 600, bold: 700, extraBold: 800, black: 900 }[w] ?? 400)
const esc = s => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
const fontStack = f => f === 'SourceHanSansSC' ? `"Source Han Sans SC","Noto Sans SC","PingFang SC",sans-serif`
  : f === 'Courier New' ? `"SFMono-Regular",Consolas,"Courier New",monospace`
  : `"PingFang SC","Noto Sans SC",system-ui,sans-serif`
const items = plan.operations.map(o => o.item?.hotAttr).filter(a => a && a.type !== 'rResCanvas').sort((a, b) => a.zIndex - b.zIndex)
const out = []
for (const a of items) {
  const left = a.x - a.w / 2, top = a.y - a.h / 2
  const common = `left:${left}px;top:${top}px;width:${a.w}px;height:${a.h}px;z-index:${a.zIndex};`
  if (['wRect', 'wOval', 'wButton'].includes(a.type)) {
    let css = common + `background:${a.fill.fillIsVisible === false ? 'transparent' : rgba(a.fill.solidColor)};`
    if (a.type === 'wOval') css += 'border-radius:50%;'
    else if (typeof a.borderRadius === 'number') css += `border-radius:${a.borderRadius}px;`
    else if (a.borderRadius) css += `border-radius:${a.borderRadius.radiusTL}px ${a.borderRadius.radiusTR}px ${a.borderRadius.radiusBR}px ${a.borderRadius.radiusBL}px;`
    if (a.border?.bdrIsVisible) {
      const s = a.borderVisibility ?? {}, w = a.border.bdrWidth
      css += `border-style:solid;border-color:${rgba(a.border.bdrColor)};border-width:${s.bdrIsVisibleT ? w : 0}px ${s.bdrIsVisibleR ? w : 0}px ${s.bdrIsVisibleB ? w : 0}px ${s.bdrIsVisibleL ? w : 0}px;`
    }
    if (a.shadow?.shadowIsVisible) css += `box-shadow:${a.shadow.offsetX}px ${a.shadow.offsetY}px ${a.shadow.blurRadius}px ${a.shadow.spreadRadius}px ${rgba(a.shadow.shadowColor)};`
    if (a.type === 'wButton') {
      const t = a.textV0
      css += `display:flex;align-items:center;justify-content:center;color:${rgba(t.textColor)};font-size:${t.fontSize}px;font-weight:${weight(t.fontWeight)};`
      out.push(`<div class="item" style="${css}">${esc(t.text)}</div>`)
      continue
    }
    out.push(`<div class="item" style="${css}"></div>`)
    continue
  }
  if (a.type === 'wRichText') {
    const s = a.richTextV1, t = a.textV1.blocks.b1?.text ?? ''
    const valign = { center: 'center', 'flex-start': 'flex-start', 'flex-end': 'flex-end' }[s.verticalAlign] ?? 'center'
    const css = common + `display:flex;align-items:${valign};justify-content:${s.horizontalAlign === 'center' ? 'center' : s.horizontalAlign === 'right' ? 'flex-end' : 'flex-start'};`
      + `color:${s.textColor};font-size:${s.fontSize}px;font-weight:${weight(s.fontWeight)};line-height:${s.lineHeight}px;font-family:${fontStack(s.fontFamily)};letter-spacing:${s.letterSpacing}px;`
      + (s.isClipText ? 'overflow:hidden;' : '')
    out.push(`<div class="item rt" style="${css}"><span style="width:100%">${esc(t)}</span></div>`)
    continue
  }
  if (a.type === 'wIcon') {
    const ic = a.iconData
    const color = a.fill?.fillIsVisible ? rgba(a.fill.solidColor) : ic.iconColor
    out.push(`<div class="item" style="${common}"><svg viewBox="${ic.viewBox}" fill="${color}" preserveAspectRatio="xMidYMid meet">${ic.path}</svg></div>`)
    continue
  }
  if (a.type === 'wMTextInput') {
    const t = a.textV0, p = t.paddingTuple
    const label = t.text || a.textInput?.prefillTextV0 || ''
    const css = common + `display:flex;align-items:${t.verticalAlign === 'center' ? 'center' : 'flex-start'};color:${rgba(t.textColor)};font-size:${t.fontSize}px;font-weight:${weight(t.fontWeight)};line-height:${t.lineHeight}px;font-family:${fontStack(t.fontFamily)};padding:${p.pT}px ${p.pR}px ${p.pB}px ${p.pL}px;overflow:hidden;`
    out.push(`<div class="item" style="${css}">${esc(label)}</div>`)
  }
}
writeFileSync(process.argv[3], `<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>STO · 课堂</title>
<style>
*{box-sizing:border-box}
html,body{margin:0;background:#E9EEF6}
body{font-family:"PingFang SC","Noto Sans SC",system-ui,sans-serif}
.stage{position:relative;width:${W}px;height:${H}px;overflow:hidden;margin:24px auto 0;background:#F2F6FC;border-radius:0;box-shadow:0 2px 6px rgba(22,35,59,.04),0 16px 40px rgba(22,35,59,.08)}
.item{position:absolute}
.rt{display:flex;white-space:pre-wrap}
svg{display:block;width:100%;height:100%}
</style></head>
<body><div class="stage">${out.join('\n')}</div></body></html>
`)
console.log('rendered', items.length, W, H)
