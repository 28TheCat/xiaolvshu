<script setup>
import { ref } from 'vue'
import SvgIcon from './SvgIcon.vue'
import { uploadImage } from '@/api/upload'

const keyword = defineModel({ type: String, default: '' })
const question = defineModel('question', { type: Boolean, default: false })
defineProps({ expanded: { type: Boolean, default: true } })
const emit = defineEmits(['search', 'open', 'input-keydown', 'uploaded'])
const input = ref(null)
const picker = ref(null)
const image = ref(null)
const uploading = ref(false)
const error = ref('')

function focus() {
    input.value?.focus()
    emit('open')
}

function setText(text) {
    keyword.value = text
    focus()
}

function handleKeydown(event) {
    if (event.isComposing || event.keyCode === 229) return
    emit('input-keydown', event)
    if (event.key === 'Enter' && !event.defaultPrevented) {
        event.preventDefault()
        if (keyword.value.trim()) emit('search')
    }
}

async function upload(event) {
    const file = event.target.files[0]
    if (!file) return
    event.target.value = ''
    uploading.value = true
    error.value = ''
    try {
        const result = await uploadImage(file)
        if (!result.success || !result.data?.url) {
            error.value = result.message || '图片上传失败'
            return
        }
        image.value = result.data
        emit('uploaded', result.data)
    } catch {
        error.value = '上传失败，请重试'
    } finally {
        uploading.value = false
    }
}

defineExpose({ focus, blur: () => input.value?.blur() })
</script>

<template>
    <div class="box" :class="{ expanded }" @click.self="focus">
        <div class="entry">
            <input ref="input" v-model="keyword" type="search" aria-label="搜索笔记或用户"
                :placeholder="question ? '输入问题，搜索相关图文' : '搜索小红书'"
                @focus="emit('open')" @click="emit('open')" @keydown="handleKeydown" />
            <button v-if="keyword" type="button" aria-label="清除搜索" @click="setText('')">
                <SvgIcon name="close" width="16" height="16" />
            </button>
        </div>
        <div v-show="expanded" class="attachment" role="status">
            <span v-if="uploading">图片上传中…</span>
            <span v-else-if="error">{{ error }}</span>
            <template v-else-if="image">
                <img :src="image.url" :alt="image.originalName" />
                <button type="button" @click="setText(image.originalName.replace(/\.[^.]+$/, ''))">填入文件名</button>
                <button type="button" aria-label="移除图片预览" @click="image = null">×</button>
            </template>
        </div>
        <div class="tools">
            <template v-if="expanded">
                <input ref="picker" hidden type="file" accept="image/jpeg,image/png,image/webp,image/gif" @change="upload" />
                <button type="button" aria-label="上传图片" :disabled="uploading" @click="emit('open'); picker.click()">
                    <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 12h18M12 3v18" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" />
                    </svg>
                </button>
                <span class="divider"></span>
                <button type="button" :aria-pressed="question" title="提取问题关键词，搜索相关图文"
                    @click="question = !question; focus()">
                    <svg width="18" height="18" viewBox="0 0 18 18" aria-hidden="true">
                        <path d="M2 15V9a7 7 0 1 1 7 7H3Q2 16 2 15Z" fill="none" stroke="currentColor" stroke-width="1.4" />
                    </svg>
                    问点点
                    <small>{{ question ? '图文' : 'ai' }}</small>
                </button>
            </template>
            <button type="button" class="submit" aria-label="搜索" :disabled="expanded && !keyword.trim()"
                @click="keyword.trim() ? emit('search') : focus()">
                <SvgIcon name="search" width="20" height="20" />
            </button>
        </div>
        <slot />
    </div>
</template>

<style scoped>
.box {
    position: relative;
    display: flex;
    align-items: center;
    box-sizing: border-box;
    height: 40px;
    min-height: 40px;
    padding: 0 10px 0 16px;
    background: var(--bg-color-secondary);
    color: var(--text-color-primary);
    border-radius: 24px;
}
.expanded {
    display: grid;
    height: auto;
    min-height: 116px;
    gap: 12px;
    padding: 16px 22px 13px;
    background: var(--bg-color-primary);
    border: 1px solid #8887;
    border-radius: 24px;
    box-shadow: 0 4px 48px #0000000e;
}
.expanded:has(.search-dropdown) {
    border-bottom-left-radius: 0;
    border-bottom-right-radius: 0;
    border-bottom-color: transparent;
}
.entry, .tools, .attachment { display: flex; align-items: center; gap: 8px; min-width: 0; }
.entry { flex: 1; }
.entry input {
    flex: 1;
    min-width: 0;
    background: transparent;
    border: none;
    outline: none;
    color: inherit;
    font-size: 16px;
    padding: 0;
}
.entry input::-webkit-search-cancel-button { display: none; }
.entry input::placeholder { color: var(--text-color-tertiary); opacity: .75; }

.tools > button, .entry button, .attachment button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    background: transparent;
    border: none;
    padding: 4px;
    min-height: 32px;
    color: inherit;
    font: inherit;
    cursor: pointer;
}
.expanded .tools { margin-inline: -4px 2px; }
.expanded .tools button[aria-pressed] { font-size: 14px; }
.divider { height: 20px; width: 1px; background: #8883; margin: 0 12px 0 8px; }
.tools button[aria-pressed=true], .attachment button, small { color: #008779; }
small { background: #dcf7f2; padding: 2px 5px; border-radius: 7px; }
.expanded .submit {
    margin-left: auto;
    border-radius: 50%;
    width: 32px;
    height: 32px;
    color: white;
    background: var(--primary-color);
}
.expanded .submit:disabled { background: #8883; cursor: default; }
.attachment { font-size: 14px; overflow-wrap: anywhere; }
.attachment:empty { display: none; }
.attachment img { width: 40px; height: 40px; border-radius: 8px; object-fit: cover; }
@media (max-width: 695px) {
    .expanded { padding: 14px; border-radius: 22px; min-height: 112px; }
    .expanded .entry input { font-size: 16px; }
    .divider { margin: 0; }
    .tools { gap: 4px; font-size: 14px; }
}
</style>
