import { inject, ref } from "vue";
import type { VueCookies } from "vue-cookies";

export type MergeId<A> = Omit<A, 'id'> &  { id:number }

export function useCookie() {
    return {
        set(key: string, value: string) {
            console.log(`设置cookie: ${key}=${value}`);
            document.cookie = `${key}=${value}; path=/; max-age=${60 * 60 * 24 * 7}`; // 7天过期
            // 同时存储到localStorage作为备份
            localStorage.setItem(`cookie_${key}`, value);
            console.log(`当前所有cookie: ${document.cookie}`);
        },
        get(key: string) {
            console.log(`尝试获取cookie: ${key}`);
            const cookieValue = document.cookie
                .split('; ')
                .find(row => row.startsWith(`${key}=`))
                ?.split('=')[1];
            
            console.log(`从cookie中获取到的值: ${cookieValue}`);
            
            // 如果cookie中没有，尝试从localStorage获取
            if (!cookieValue) {
                const localValue = localStorage.getItem(`cookie_${key}`);
                console.log(`从localStorage中获取到的值: ${localValue}`);
                return localValue;
            }
            
            return cookieValue;
        },
        remove(key: string) {
            console.log(`删除cookie: ${key}`);
            document.cookie = `${key}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT`;
            localStorage.removeItem(`cookie_${key}`);
            console.log(`删除后的所有cookie: ${document.cookie}`);
        }
    }
}

// Toast 相关
const toastMessage = ref('');
const toastVisible = ref(false);

export const showToast = (message: string) => {
    // 立即重置之前的计时器，以确保新消息能立即显示
    toastVisible.value = false;
    
    // 小延迟后显示新消息，避免闪烁
    setTimeout(() => {
        toastMessage.value = message;
        toastVisible.value = true;
    }, 10);

    // 自动隐藏
    setTimeout(() => {
        toastVisible.value = false;
    }, 3000); // 3秒后隐藏
};

// Toast 组件
export const useToast = () => {
    return {
        toastMessage,
        toastVisible,
    };
};