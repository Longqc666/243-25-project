import { ElMessage } from 'element-plus'
import router from '../router'
import axios from "axios";

const request = axios.create({
    baseURL: import.meta.env.VITE_BASE_URL,
    timeout: 30000  // 后台接口超时时间设置
})

// request 拦截器
// 可以自请求发送前对请求做一些处理
request.interceptors.request.use(config => {
    config.headers['Content-Type'] = 'application/json;charset=utf-8';
    // 临时身份头：登录鉴权（分工表 C6）合入前，后端用它识别当前商家；
    // C6 换成 Authorization: Bearer <token> 后，删掉这两行即可。
    try {
        const user = JSON.parse(localStorage.getItem('system-user') || 'null')
        if (user && user.id) {
            config.headers['X-User-Id'] = user.id
            config.headers['X-User-Role'] = user.role
        }
    } catch (e) {
        // 本地缓存损坏时按未登录处理，由后端返回 401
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
        // 当权限验证不通过的时候给出提示
        if (res.code === '401') {
            ElMessage.error(res.msg);
            router.push("/login")
        }
        return res;
    },
        error => {
        console.log('err' + error)
        return Promise.reject(error)
    }
)


export default request
