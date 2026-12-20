import http, { service } from "@/utils/http";
import type {
  loginQueryInterface,
  PasswordChange,
  PhoneChange,
  ProfileCodePurpose,
  PasswordSetup,
  SmsCodeQueryInterface,
  UserInfoInterface
} from "@/api/user/types";

/**
 * @description 登录
 * @param params
 */
export function login(params: loginQueryInterface) {
  return http.post<string>(`/app/login`, params);
}

/**
 * @description 获取短信验证码
 * @param params
 */
export function getSmsCode(params: SmsCodeQueryInterface) {
  return http.get(`/app/login/getCode`, params);
}

export function register(params: PasswordSetup) {
  return http.post<void>("/app/login/register", params);
}

export function resetPassword(params: PasswordSetup) {
  return http.post<void>("/app/login/resetPassword", params);
}

/**
 * @description 获取用户信息
 */
export function getUserInfo() {
  return http.get<UserInfoInterface>(`/app/info`);
}

export function getAvatar(imageId: string) {
  return service.get<Blob, Blob>(`/app/profile/avatar/${imageId}`, {
    responseType: "blob"
  });
}

export function saveProfile(nickname: string, avatar?: Blob) {
  const form = new FormData();
  form.append("nickname", nickname);
  if (avatar) form.append("avatar", avatar, "avatar.jpg");
  return http.post<UserInfoInterface>("/app/profile", form);
}

export function sendProfileCode(purpose: ProfileCodePurpose, phone?: string) {
  const form = new URLSearchParams({ purpose });
  if (purpose !== "password" && phone) form.set(purpose, phone);
  return http.post<void>("/app/profile/code", form);
}

export function changePhone(data: PhoneChange) {
  return http.put<void>("/app/profile/phone", data);
}

export function changePassword(data: PasswordChange) {
  return http.put<void>("/app/profile/password", data);
}
