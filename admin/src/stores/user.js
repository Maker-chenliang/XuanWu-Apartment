import {
  defineStore
} from "pinia";

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '',
    userInfo: {},
  }),
  getters: {
    // 0 管理员 / 1 普通用户 / 3 超级管理员。
    roleType: (state) => state.userInfo?.type,
  },
  actions: {
    setToken(token) {
      this.token = token
    },
    setUserInfo(info) {
      this.userInfo = info
    },
    logout() {
      this.$reset()
      localStorage.removeItem('user')
    },
  },
  persist: true
})
