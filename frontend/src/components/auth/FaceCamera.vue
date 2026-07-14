<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const props=defineProps<{action:string}>()
const emit=defineEmits<{captured:[frames:Blob[]];error:[message:string]}>()
const video=ref<HTMLVideoElement>();const ready=ref(false),capturing=ref(false),phase=ref<'idle'|'baseline'|'action'>('idle');let stream:MediaStream|undefined
const actionText:Record<string,string>={BLINK:'请自然眨眼',TURN_LEFT:'请缓慢向左转头',TURN_RIGHT:'请缓慢向右转头',OPEN_MOUTH:'请张开嘴巴'}
const wait=(milliseconds:number)=>new Promise(resolve=>setTimeout(resolve,milliseconds))

async function start(){
  if(!window.isSecureContext&&location.hostname!=='localhost'){emit('error','摄像头只能在 HTTPS 环境中使用');return}
  if(!navigator.mediaDevices?.getUserMedia){emit('error','当前浏览器或设备不支持摄像头');return}
  try{
    stream=await navigator.mediaDevices.getUserMedia({video:{facingMode:'user'},audio:false})
    if(video.value){video.value.srcObject=stream;await video.value.play();ready.value=true}
  }catch(error){
    const name=error instanceof DOMException?error.name:''
    emit('error',name==='NotAllowedError'?'未获得摄像头权限':name==='NotFoundError'?'未检测到摄像头':'摄像头启动失败')
  }
}
function stop(){stream?.getTracks().forEach(track=>track.stop());stream=undefined;ready.value=false}
function captureFrame():Promise<Blob>{
  const source=video.value;if(!source||!ready.value)return Promise.reject(new Error('摄像头尚未就绪'))
  const canvas=document.createElement('canvas');canvas.width=source.videoWidth||640;canvas.height=source.videoHeight||480
  canvas.getContext('2d')?.drawImage(source,0,0,canvas.width,canvas.height)
  return new Promise((resolve,reject)=>canvas.toBlob(blob=>blob?resolve(blob):reject(new Error('照片采集失败')),'image/jpeg',.9))
}
async function capture(){
  if(capturing.value)return
  capturing.value=true;phase.value='baseline'
  try{
    const frames:Blob[]=[]
    await wait(350)
    for(let index=0;index<2;index++){frames.push(await captureFrame());await wait(300)}
    phase.value='action';await wait(450)
    for(let index=0;index<8;index++){frames.push(await captureFrame());if(index<7)await wait(250)}
    emit('captured',frames)
  }
  catch(error){emit('error',error instanceof Error?error.message:'照片采集失败')}
  finally{capturing.value=false;phase.value='idle'}
}
onMounted(start);onBeforeUnmount(stop);defineExpose({stop,capture})
</script>
<template><div class="face-camera"><div class="face-camera__preview"><video ref="video" muted playsinline/><div class="face-camera__guide"><span>{{ phase==='baseline'?'请保持正脸':phase==='action'?(actionText[props.action]||'请完成提示动作'):'点击开始后先保持正脸' }}</span></div></div><p class="face-camera__hint">{{ phase==='action'?'现在完成动作':phase==='baseline'?'正在采集基准画面':'动作将在基准画面采集后提示' }}</p><el-button type="primary" :loading="capturing" :disabled="!ready" @click="capture">开始活体检测</el-button></div></template>
<style scoped>.face-camera{display:grid;justify-items:center;gap:14px}.face-camera__preview{position:relative;width:min(560px,100%);overflow:hidden;aspect-ratio:4/3;border-radius:22px;background:#102f2a}.face-camera video{width:100%;height:100%;object-fit:cover;transform:scaleX(-1)}.face-camera__guide{position:absolute;inset:14% 25%;border:3px solid #70d7bf;border-radius:48% 48% 44% 44%;box-shadow:0 0 0 999px #071f1a66}.face-camera__guide span{position:absolute;bottom:-42px;left:50%;width:max-content;transform:translateX(-50%);color:#fff}.face-camera__hint{margin:0;color:#52736b;font-weight:600}</style>
