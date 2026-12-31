export const stripExt = (name) => String(name || '').replace(/\.[^.]+$/, '')

/**
 * 课件展示标题：AI 生成课件优先展示 deck.json 里的 AI 总结标题与副标题，
 * 统一显示为《主标题》副标题；不带副标题时仅显示《主标题》。
 * 导入课件没有 aiTitle 时回退去掉扩展名的文件名。
 */
export function coursewareTitle(item, {
  bracket = true,
  withSubtitle = true
} = {}) {
  const aiTitle = String(item?.aiTitle || '').trim().replace(/^《+|》+$/g, '').trim()
  if (aiTitle) {
    const title = bracket ? `《${aiTitle}》` : aiTitle
    const subtitle = withSubtitle ? String(item?.aiSubtitle || '').trim() : ''
    return subtitle ? `${title}${subtitle}` : title
  }
  return stripExt(item?.fileName)
}
