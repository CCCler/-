import {Client} from '@stomp/stompjs'
import {onBeforeUnmount,ref} from 'vue'
export interface MonitorMessage{type:'ALARM_CREATED'|'ALARM_UPDATED'|'DEVICE_STATUS_CHANGED'|'ENVIRONMENT_CHANGED'|'ENERGY_ABNORMAL';data:unknown}
export function useMonitorSocket(onMessage:(message:MonitorMessage)=>void){const connected=ref(false);let client:Client|undefined
 function connect(){const token=localStorage.getItem('lab-platform-token');if(!token)return;client=new Client({brokerURL:`${location.protocol==='https:'?'wss':'ws'}://${location.host}/ws/monitor`,connectHeaders:{Authorization:`Bearer ${token}`},reconnectDelay:5000,onConnect:()=>{connected.value=true;client?.subscribe('/topic/monitor',m=>onMessage(JSON.parse(m.body) as MonitorMessage))},onDisconnect:()=>connected.value=false,onWebSocketClose:()=>connected.value=false});client.activate()}
 function disconnect(){client?.deactivate();client=undefined;connected.value=false}onBeforeUnmount(disconnect);return{connected,connect,disconnect}}
