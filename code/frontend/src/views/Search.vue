<script setup>
import { onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const filters = [
  { key: 'keyword', label: '花名', placeholder: '例如玫瑰' },
  { key: 'theme', label: '花语或场景', placeholder: '例如生日' },
  { key: 'color', label: '颜色', optionsKey: 'colors' },
  { key: 'festival', label: '节日档期', optionsKey: 'festivals' },
  { key: 'minPrice', label: '最低价（元/束）', price: true },
  { key: 'maxPrice', label: '最高价（元/束）', price: true },
]
const sortOptions = [
  { value: 'newest', label: '最新上架' },
  { value: 'price_asc', label: '价格从低到高' },
  { value: 'price_desc', label: '价格从高到低' },
]
const form = reactive({ sort: 'newest' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const requestError = ref('')
const inputError = ref('')
const optionsError = ref('')
const filterOptions = ref({ colors: [], festivals: [] })
const optionsController = new AbortController()
let pending

function queryFields(query) {
  return Object.fromEntries(filters.map(({ key }) => [key, typeof query[key] === 'string' ? query[key].trim() : '']))
}

function validatePrices({ minPrice, maxPrice }) {
  const price = /^[0-9]{1,8}(\.[0-9]{1,2})?$/
  if ([minPrice, maxPrice].some(value => value && !price.test(value))) {
    return '请输入有效的价格，最多保留两位小数。'
  }
  if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
    return '最低价格不能大于最高价格。'
  }
  return ''
}

async function loadFilterOptions() {
  optionsError.value = ''
  try {
    const result = await request.get('/flower/filter-options', { signal: optionsController.signal })
    if (optionsController.signal.aborted) return
    if (result.code !== '200') throw new Error(result.msg)
    filterOptions.value = result.data
  } catch {
    if (!optionsController.signal.aborted) optionsError.value = '颜色和节日档期加载失败。'
  }
}

async function load() {
  pending?.abort()
  const query = route.query
  const fields = queryFields(query)
  const sort = sortOptions.some(option => option.value === query.sort) ? query.sort : 'newest'
  const current = Number(query.page)
  page.value = Number.isInteger(current) && current > 0 && current <= 214748364 ? current : 1
  Object.assign(form, fields, { sort })
  inputError.value = validatePrices(fields)
  requestError.value = ''
  list.value = []
  total.value = 0
  loading.value = false
  if (inputError.value) return

  const controller = new AbortController()
  pending = controller
  loading.value = true
  try {
    const result = await request.get('/flower/search', {
      params: { ...fields, sort, page: page.value },
      signal: controller.signal,
    })
    if (controller.signal.aborted) return
    if (result.code !== '200') throw new Error(result.msg || '检索失败，请重试。')
    const { list: results, total: count, pages } = result.data
    if (pages > 0 && page.value > pages) {
      await router.replace({ name: 'flower-search', query: { ...query, page: pages } })
      return
    }
    list.value = results
    total.value = count
  } catch (error) {
    if (!controller.signal.aborted) {
      requestError.value = error.response?.data?.msg || '检索暂时失败，请重试。'
    }
  } finally {
    if (!controller.signal.aborted) loading.value = false
  }
}

function navigate(query) {
  const location = { name: 'flower-search', query }
  if (router.resolve(location).fullPath === route.fullPath) {
    return load()
  }
  return router.push(location)
}

function search() {
  const values = queryFields(form)
  inputError.value = validatePrices(values)
  if (inputError.value) return
  const query = Object.fromEntries(Object.entries(values).filter(([, value]) => value))
  if (form.sort !== 'newest') query.sort = form.sort
  return navigate(query)
}

watch(() => route.fullPath, () => {
  if (route.name === 'flower-search') load()
}, { immediate: true })
onMounted(loadFilterOptions)
onBeforeUnmount(() => {
  pending?.abort()
  optionsController.abort()
})
</script>

<template>
  <main class="catalog">
    <header>
      <h1>选购花束</h1>
      <router-link to="/home">返回系统首页</router-link>
    </header>
    <form class="filters" novalidate @submit.prevent="search">
      <label v-for="field in filters" :key="field.key">
        {{ field.label }}
        <select v-if="field.optionsKey" v-model="form[field.key]">
          <option value="">全部</option>
          <option v-if="form[field.key] && !filterOptions[field.optionsKey].includes(form[field.key])"
            :value="form[field.key]" disabled hidden>{{ form[field.key] }}</option>
          <option v-for="option in filterOptions[field.optionsKey]" :key="option" :value="option">{{ option }}</option>
        </select>
        <input v-else v-model.trim="form[field.key]" :inputmode="field.price ? 'decimal' : 'text'"
          :placeholder="field.placeholder" :maxlength="field.price ? 11 : 100">
      </label>
      <label>
        排序
        <select v-model="form.sort" @change="search">
          <option v-for="option in sortOptions" :key="option.value" :value="option.value">{{ option.label }}</option>
        </select>
      </label>
      <div class="actions">
        <el-button type="primary" native-type="submit">检索</el-button>
        <el-button native-type="button" @click="navigate({})">重置</el-button>
      </div>
    </form>
    <div v-if="optionsError" role="alert" class="message">
      {{ optionsError }} <el-button native-type="button" @click="loadFilterOptions">重新加载选项</el-button>
    </div>
    <p v-if="inputError" role="alert" class="message">{{ inputError }}</p>
    <p v-if="loading" role="status" class="message">正在检索花束…</p>
    <div v-else-if="requestError" role="alert" class="message">
      {{ requestError }} <el-button native-type="button" @click="load">重试</el-button>
    </div>
    <p v-else-if="!inputError && !list.length" role="status" class="message">没有符合条件的可预订花束。</p>
    <ul v-if="list.length" class="results">
      <li v-for="flower in list" :key="flower.id">
        <router-link :to="{ name: 'flower-detail', params: { id: flower.id }, query: route.query }">
          <img v-if="flower.image" :src="flower.image" alt="" loading="lazy">
          <div v-else class="no-image">暂无图片</div>
          <div class="card-info">
            <strong>{{ flower.name }}</strong>
            <span>¥{{ Number(flower.price).toFixed(2) }} / 束</span>
            <span>剩余 {{ flower.stock }} 束</span>
          </div>
        </router-link>
      </li>
    </ul>
    <el-pagination v-if="total > 10" :current-page="page" :page-size="10" :total="total"
      layout="prev, pager, next" @current-change="next => navigate({ ...route.query, page: next })" />
  </main>
</template>

<style scoped>
.catalog { max-width: 1120px; margin: 0 auto; padding: 28px 20px; color: #24352d; }
header { display: flex; align-items: baseline; justify-content: space-between; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; }
h1 { margin: 0; font-size: 30px; font-weight: 650; }
header a { color: #336149; text-decoration: underline; }
.filters { background: #f5f8f5; border: 1px solid #dce7de; padding: 16px; border-radius: 8px; display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 12px; }
label { display: grid; gap: 5px; font-size: 14px; }
input, select { width: 100%; box-sizing: border-box; padding: 8px 10px; border-radius: 5px; border: 1px solid #b6c6b9; background: white; color: inherit; font: inherit; }
.actions { display: flex; align-items: flex-end; }
.results { display: grid; grid-template-columns: repeat(auto-fill, minmax(190px, 1fr)); gap: 16px; padding: 0; margin: 22px 0; list-style: none; }
.results a { display: block; color: inherit; text-decoration: none; border: 1px solid #dce7de; border-radius: 8px; overflow: hidden; }
.results a:hover, .results a:focus-visible { outline: 2px solid #5d8868; }
.results img, .no-image { width: 100%; height: 145px; object-fit: cover; display: grid; place-items: center; background: #edf3ed; color: #52665a; }
.card-info { display: grid; gap: 6px; padding: 12px; }
.card-info span { font-size: 14px; }
.message { margin: 18px 0; }
</style>
