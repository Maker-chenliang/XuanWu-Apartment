// 登录
export type loginQueryInterface =
  | { phone: string; password: string }
  | { phone: string; code: string };

export type SmsPurpose = "login" | "register" | "reset";

export interface PasswordSetup {
  phone: string;
  password: string;
  code: string;
}
// 获取短信验证码
export interface SmsCodeQueryInterface {
  purpose: SmsPurpose;
  // 手机号码
  phone: string;
}

// 用户信息
export interface UserInfoInterface {
  phone: string;
  // 头像
  avatarUrl: string | null;
  // 用户名
  nickname: string;
}

export type ProfileCodePurpose = "password" | "oldPhone" | "newPhone";

export interface PhoneChange {
  oldPhone: string;
  newPhone: string;
  oldCode: string;
  newCode: string;
}

export type PasswordChange = { newPassword: string } & (
  | { currentPassword: string }
  | { code: string }
);
// 用户state
export interface UserStateInterface {
  // 用户信息
  userInfo: UserInfoInterface | null;
  // token
  token: string | null;
}
