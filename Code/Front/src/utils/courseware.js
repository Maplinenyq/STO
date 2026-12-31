export const stripExt = (name) => String(name || '').replace(/\.[^.]+$/, '')

/**
 * 课件展示标题：AI 生成课件优先展示 deck.json 里的 AI 总结标题，并统一包成《...》；
 * 导入课件没有 aiTitle 时回退去掉扩展名的文件名。
 */
export function coursewareTitle(item, { bracket = true } = {}) {
  const aiTitle = String(item?.aiTitle || '').trim().replace(/^《+|》+$/g, '').trim()
  if (aiTitle) {
    return bracket ? `《${aiTitle}》` : aiTitle
  }
  return stripExt(item?.fileName)
}
