// 纯前端模拟认证：账号数据存 localStorage，仅用于后端未就绪阶段。
// 后端就绪后删除本文件，改为调用 api/index.js 中的 login / register 即可。
const USERS_KEY = 'sto_users'

// djb2 简易哈希，避免明文存储密码（仅演示，不等同于真实加密）
function hash(str) {
  let h = 5381
  for (let i = 0; i < str.length; i++) {
    h = ((h << 5) + h + str.charCodeAt(i)) >>> 0
  }
  return h.toString(16)
}

const ADMIN_SEED = {
  username: 'admin',
  phone: '',
  name: '系统管理员',
  role: 'ADMIN',
  password: hash('123')
}

function seed() {
  const list = [ADMIN_SEED]
  localStorage.setItem(USERS_KEY, JSON.stringify(list))
  return list
}

function loadUsers() {
  const raw = localStorage.getItem(USERS_KEY)
  if (!raw) return seed()
  try {
    const list = JSON.parse(raw)
    if (!Array.isArray(list)) return seed()
    // 管理员账号固定存在，避免被清空后无法登录
    if (!list.some((u) => u.username === 'admin')) {
      const merged = [ADMIN_SEED, ...list]
      localStorage.setItem(USERS_KEY, JSON.stringify(merged))
      return merged
    }
    return list
  } catch {
    return seed()
  }
}

function saveUsers(list) {
  localStorage.setItem(USERS_KEY, JSON.stringify(list))
}

const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function makeToken(role) {
  return `mock.${role}.${Date.now().toString(36)}.${Math.random().toString(36).slice(2, 10)}`
}

export function phoneExists(phone) {
  return loadUsers().some((u) => u.phone === phone)
}

export function createSmsCode() {
  return String(Math.floor(100000 + Math.random() * 900000))
}

export async function mockLogin({ username, password, role }) {
  await delay(600)
  const account = (username || '').trim()
  const users = loadUsers()
  const user = users.find((u) => u.username === account)

  if (!user) throw new Error('账号不存在，请先注册或检查输入')
  if (user.password !== hash(password)) throw new Error('密码错误，请重新输入')
  if (user.role !== role) {
    throw new Error(role === 'ADMIN' ? '该账号不是管理员账号，请切换为学生登录' : '该账号不是学生账号，请切换为管理员登录')
  }

  return {
    token: makeToken(user.role),
    userInfo: { id: user.username, name: user.name, role: user.role, phone: user.phone }
  }
}

export async function mockRegister({ name, phone, password }) {
  await delay(600)
  const users = loadUsers()
  if (users.some((u) => u.phone === phone)) {
    throw new Error('该手机号已注册，请直接登录')
  }
  const user = {
    username: phone,
    phone,
    name: name.trim(),
    role: 'STUDENT',
    password: hash(password)
  }
  users.push(user)
  saveUsers(users)

  return {
    token: makeToken('STUDENT'),
    userInfo: { id: user.username, name: user.name, role: user.role, phone: user.phone }
  }
}

export async function mockResetPassword({ phone, password }) {
  await delay(600)
  const users = loadUsers()
  const user = users.find((u) => u.phone === phone)
  if (!user) throw new Error('该手机号未注册，请先注册账号')
  user.password = hash(password)
  saveUsers(users)
  return true
}
