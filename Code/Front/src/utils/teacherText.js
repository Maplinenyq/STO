// 教师姓名、性格标签、开场白的内置多语言文案。
// 数据库里只保存一份中文基础内容；界面切到英文/日文时按原文精确映射，
// 管理员新增或修改的自定义文案未命中映射时自动回退中文原文。
const NAME_I18N = {
  '小枫': { en: 'Xiaofeng', ja: '小楓' },
  '林汐': { en: 'Lin Xi', ja: '林汐' },
  '周原': { en: 'Zhou Yuan', ja: '周原' },
  '苏晴': { en: 'Su Qing', ja: '蘇晴' },
  '夏禾': { en: 'Xia He', ja: '夏禾' },
  '叶知秋': { en: 'Ye Zhiqiu', ja: '葉知秋' },
  '苏墨': { en: 'Su Mo', ja: '蘇墨' },
  '温言': { en: 'Wen Yan', ja: '温言' },
  '秦月': { en: 'Qin Yue', ja: '秦月' },
  '诺娅': { en: 'Nuoya', ja: '諾婭' }
}

const TAG_I18N = {
  '逻辑清晰': { en: 'Clear & logical', ja: '論理明快' },
  '治学严谨': { en: 'Rigorous & thorough', ja: '徹底した指導' },
  '项目经验丰富': { en: 'Rich project experience', ja: '実践経験豊富' },
  '耐心细致': { en: 'Patient & attentive', ja: '根気強く丁寧' },
  '思路严谨': { en: 'Rigorous thinking', ja: '論理的思考' },
  '举一反三': { en: 'Teaches by analogy', ja: '応用力を育てる' },
  '善于启发': { en: 'Inspiring', ja: '発想を引き出す' },
  '注重实验': { en: 'Experiment-driven', ja: '実験を重視' },
  '轻松活泼': { en: 'Relaxed & lively', ja: '楽しく活発' },
  '发音标准': { en: 'Clear pronunciation', ja: '正確な発音' },
  '情景对话': { en: 'Situational dialogue', ja: '場面別会話' },
  '亲和力强': { en: 'Friendly & approachable', ja: '親しみやすい' },
  '讲解细致': { en: 'Detailed explanations', ja: '丁寧な解説' },
  '表达细腻': { en: 'Nuanced expression', ja: '繊細な表現' },
  '阅读扎实': { en: 'Strong reading skills', ja: '確かな読解力' },
  '启发思考': { en: 'Thought-provoking', ja: '考える力を育む' },
  '沉稳大气': { en: 'Calm & composed', ja: '落ち着いた風格' },
  '案例丰富': { en: 'Rich real-world examples', ja: '豊富な事例' },
  '深入浅出': { en: 'Makes complex ideas simple', ja: 'わかりやすく噛み砕く' },
  '温柔知性': { en: 'Gentle & insightful', ja: '優しく知性的' },
  '条理清晰': { en: 'Well-structured', ja: '筋道立った説明' },
  '循循善诱': { en: 'Guides step by step', ja: '段階的に導く' },
  '优雅从容': { en: 'Graceful & calm', ja: '優雅で落ち着いた' },
  '善于归纳': { en: 'Great at summarizing', ja: '要点整理が得意' },
  '活泼开朗': { en: 'Cheerful & outgoing', ja: '明るく活発' }
}

const GREETING_I18N = {
  '你好，我是计算机老师陈数。课件已解析完成，想先从哪一部分开始？': {
    en: "Hello, I'm Chen Shu, your computer science teacher. The courseware is ready—where would you like to start?",
    ja: 'こんにちは、コンピュータの先生・陳数です。教材の解析が完了しました。どこから始めましょうか？'
  },
  '你好，我是数学老师林汐，我们一步一步把题理清。': {
    en: "Hi, I'm Lin Xi, your math teacher. Let's work through the problems step by step.",
    ja: 'こんにちは、数学の先生・林汐です。一歩ずつ問題を整理していきましょう。'
  },
  '你好，我是物理老师周原，我们把现象拆成可验证的模型。': {
    en: "Hi, I'm Zhou Yuan, your physics teacher. Let's break phenomena down into testable models.",
    ja: 'こんにちは、物理の先生・周原です。現象を検証可能なモデルに分解していきましょう。'
  },
  '你好，我是英语老师苏晴，放松一点，大胆开口说。': {
    en: "Hi, I'm Su Qing, your English teacher. Relax and don't be afraid to speak up.",
    ja: 'こんにちは、英語の先生・蘇晴です。リラックスして、思い切って話してみましょう。'
  },
  '你好，我是化学老师夏禾，我们一起把反应过程看清楚。': {
    en: "Hi, I'm Xia He, your chemistry teacher. Let's take a close look at how reactions happen.",
    ja: 'こんにちは、化学の先生・夏禾です。反応の過程を一緒にじっくり見ていきましょう。'
  },
  '你好，我是语文老师叶知秋，我们一起来读文本里的细节。': {
    en: "Hi, I'm Ye Zhiqiu, your Chinese literature teacher. Let's read between the lines together.",
    ja: 'こんにちは、国語の先生・葉知秋です。文章の細部を一緒に読み解いていきましょう。'
  },
  '同学们好，我是苏墨。不求快，但求把每个概念都讲透。': {
    en: "Hello everyone, I'm Su Mo. We won't rush—we'll make sure every concept is truly clear.",
    ja: '皆さん、こんにちは。蘇墨です。急がず、一つひとつの概念をしっかり理解していきましょう。'
  },
  '同学们好，我是温言。别怕出错，我们一起慢慢把它弄明白。': {
    en: "Hello everyone, I'm Wen Yan. Don't worry about mistakes—we'll figure it out together, slowly.",
    ja: '皆さん、こんにちは。温言です。間違いを恐れず、一緒にゆっくり理解していきましょう。'
  },
  '同学们好，我是秦月。学得慢没关系，跟着节奏来就好。': {
    en: "Hello everyone, I'm Qin Yue. It's okay to learn slowly—just follow along at your own pace.",
    ja: '皆さん、こんにちは。秦月です。覚えるのがゆっくりでも大丈夫。自分のペースでついてきてください。'
  },
  '哈喽，我是诺娅！一起把知识点拆开揉碎，慢慢消化～': {
    en: "Hey there, I'm Nuoya! Let's break down the key points and digest them bit by bit.",
    ja: 'ハロー、ノアです！知識を一つひとつ分解して、ゆっくり身につけていきましょう〜'
  }
}

function currentLang(locale) {
  const value = String(locale || '').toLowerCase()
  if (value.startsWith('en')) return 'en'
  if (value.startsWith('ja')) return 'ja'
  return 'zh'
}

export function localizeTeacherName(name, locale) {
  const text = String(name || '').trim()
  if (!text) return ''
  const lang = currentLang(locale)
  if (lang === 'zh') return text
  return NAME_I18N[text]?.[lang] || text
}

export function localizeTeacherTags(tags, locale) {
  const list = String(tags || '')
    .split(/[,，]/)
    .map((tag) => tag.trim())
    .filter(Boolean)
  const lang = currentLang(locale)
  if (lang === 'zh') return list
  return list.map((tag) => TAG_I18N[tag]?.[lang] || tag)
}

export function localizeTeacherGreeting(greeting, locale) {
  const text = String(greeting || '').trim()
  if (!text) return ''
  const lang = currentLang(locale)
  if (lang === 'zh') return text
  return GREETING_I18N[text]?.[lang] || text
}
