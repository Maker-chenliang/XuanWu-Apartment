import {
  reactive
} from 'vue'

const STORAGE_KEY = 'headerTabs'

function loadState() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const data = JSON.parse(raw)
    if (!Array.isArray(data.HeaderTabs) || data.HeaderTabs.length === 0) return null
    return data
  } catch {
    return null
  }
}

const saved = loadState()
const initialTabs = saved?.HeaderTabs ?? [{
  topic: "首页",
  path: '/index'
}]

// 恢复的激活项可能已经被删掉了，兜底回第一个标签
const initialActive = initialTabs.some(t => t.path === saved?.TabsActiveName) ?
  saved.TabsActiveName :
  initialTabs[0].path

const state = reactive({
  // tabs面包屑的数据
  HeaderTabs: initialTabs,
  TabsActiveName: initialActive
})

function saveState() {
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({
      HeaderTabs: state.HeaderTabs,
      TabsActiveName: state.TabsActiveName
    }))
  } catch {
    //
  }
}

export {
  state
}

export const updateTabsActiveName = (msg) => {
  state.TabsActiveName = msg
  saveState()
}

export const addHeaderTabs = (msg) => {
  // 已存在就不重复添加
  const exists = state.HeaderTabs.some(t => t.path === msg.path)
  if (!exists) {
    state.HeaderTabs.push(msg)
  }
  state.TabsActiveName = msg.path
  saveState()
}

export const removeHeaderTabs = (msg) => {
  const index = state.HeaderTabs.findIndex(item => item.path === msg)
  if (index === -1) return

  state.HeaderTabs.splice(index, 1)

  // 删光了：把首页加回去并激活
  if (state.HeaderTabs.length === 0) {
    state.HeaderTabs.push({
      topic: '首页',
      path: '/index'
    })
    state.TabsActiveName = '/index'
    saveState()
    return
  }

  // 删的不是当前激活的标签，不用切
  if (state.TabsActiveName !== msg) {
    saveState()
    return
  }

  // 优先右边那个，删的是最后一个就用左边那个
  const next = state.HeaderTabs[index] ?? state.HeaderTabs[index - 1]
  state.TabsActiveName = next.path
  saveState()
}

// 退出登录时调用：切换账号时清空标签
export const resetHeaderTabs = () => {
  state.HeaderTabs.splice(0, state.HeaderTabs.length, {
    topic: '首页',
    path: '/index'
  })
  state.TabsActiveName = '/index'
  saveState()
}
