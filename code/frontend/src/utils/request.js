import { ElMessage } from 'element-plus'
import router from '../router'
import axios from "axios";
import { authorizationHeaders, clearSession } from './session'

const request = axios.create({
    baseURL: import.meta.env.VITE_BASE_URL,
    timeout: 30000  // 后台接口超时时间设置
})

// request 拦截器
// 可以自请求发送前对请求做一些处理
request.interceptors.request.use(config => {
    config.headers['Content-Type'] = 'application/json;charset=utf-8';
    // 登录鉴权（C6）已合入：统一用 Authorization: Bearer <token>，不再发送临时身份头。
    if (config.url !== '/login') {
        Object.assign(config.headers, authorizationHeaders())
    }
    return config
}, error => {
    return Promise.reject(error)
});

// response 拦截器
// 可以在接口响应后统一处理结果
request.interceptors.response.use(
    response => {
        let res = response.data;
        // 如果是返回的文件
        if (response.config.responseType === 'blob') {
            return res
        }
        // 兼容服务端返回的字符串数据
        if (typeof res === 'string') {
            res = res ? JSON.parse(res) : res
        }
        return res;
    },
    error => {
        const response = error.response
        const data = response?.data
        if (response?.status === 401 && error.config?.url !== '/login') {
            const sentAuthorization = error.config?.headers?.Authorization
            if (sentAuthorization === authorizationHeaders().Authorization) {
                clearSession()
                const path = router.currentRoute.value.path
                const viewingOrders = /^\/(my-orders|orders)(\/\d+)?\/?$/.test(path)
                if (!viewingOrders) ElMessage.error('请重新登录')
                router.replace(viewingOrders ? '/login?returnTo=orders' : '/login')
            }
        }
        if ([400, 401, 403, 409].includes(response?.status) && data?.code) {
            return data
        }
        return Promise.reject(error)
    }
)


export default request
