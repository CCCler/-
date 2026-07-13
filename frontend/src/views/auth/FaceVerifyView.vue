<script setup lang="ts">
import { onMounted,ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import FaceCamera from '../../components/auth/FaceCamera.vue'
import { faceAuthApi } from '../../api/faceAuth'
import { FACE_LIVENESS_ACTION_KEY,FACE_TICKET_EXPIRES_KEY,FACE_TICKET_KEY,useAuthStore } from '../../stores/auth'

const router=useRouter(),auth=useAuthStore(),camera=ref<InstanceType<typeof FaceCamera>>(),verifying=ref(false),errorMessage=ref('')
const action=ref(sessionStorage.getItem(FACE_LIVENESS_ACTION_KEY)||'')
function validTicket(){const ticket=sessionStorage.getItem(FACE_TICKET_KEY),expires=Number(sessionStorage.getItem(FACE_TICKET_EXPIRES_KEY));return ticket&&expires>Date.now()?ticket:null}
function clearTicket(){sessionStorage.removeItem(FACE_TICKET_KEY);sessionStorage.removeItem(FACE_TICKET_EXPIRES_KEY);sessionStorage.removeItem(FACE_LIVENESS_ACTION_KEY)}
async function verify(frames:Blob[]){
  const ticket=validTicket();if(!ticket){clearTicket();await router.replace('/login');return}
  verifying.value=true;errorMessage.value=''
  try{const result=await faceAuthApi.verify(ticket,frames);auth.applyAuthenticatedResult(result);clearTicket();camera.value?.stop();await router.replace('/dashboard')}
  catch(error){errorMessage.value=error instanceof Error?error.message:'人脸验证失败';ElMessage.error(errorMessage.value)}
  finally{verifying.value=false}
}
function cameraError(message:string){errorMessage.value=message}
function back(){clearTicket();camera.value?.stop();router.replace('/login')}
onMounted(()=>{if(!validTicket()||!action.value){clearTicket();router.replace('/login')}})
</script>
<template><main class="face-page"><section class="face-card"><header><p class="eyebrow">ADMIN SECURITY</p><h1>管理员人脸验证</h1><p>账号密码已验证，请按随机提示完成活体动作后进入系统。</p></header><FaceCamera ref="camera" :action="action" v-loading="verifying" @captured="verify" @error="cameraError"/><el-alert v-if="errorMessage" :title="errorMessage" type="error" show-icon :closable="false"/><el-button text @click="back">返回账号登录</el-button></section></main></template>
<style scoped>.face-page{display:grid;place-items:center;min-height:100vh;padding:28px;background:linear-gradient(135deg,#edf7f4,#f8fbfa)}.face-card{display:grid;gap:22px;width:min(720px,100%);padding:32px;border:1px solid #d7e7e2;border-radius:26px;background:#fff;box-shadow:0 24px 70px #183d3320;text-align:center}.face-card h1{margin:8px 0}.face-card p{color:#647b75}.eyebrow{font:700 12px/1 monospace;letter-spacing:.18em;color:#16836f!important}</style>
