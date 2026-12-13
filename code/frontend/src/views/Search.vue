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
  <div class="storefront">
    <section class="card filters-card">
      <div class="toolbar">
        <h2>
          选购花束
          <span v-if="!loading && !inputError" class="count">共 {{ total }} 束可预订</span>
        </h2>
        <div class="toolbar-actions">
          <el-button plain @click="navigate({})">重置</el-button>
          <el-button type="primary" @click="search">检索</el-button>
        </div>
      </div>

      <form class="filters" novalidate @submit.prevent="search">
        <label v-for="field in filters" :key="field.key">
          <span>{{ field.label }}</span>
          <el-select v-if="field.optionsKey" v-model="form[field.key]" clearable placeholder="全部" filterable>
            <el-option v-for="option in filterOptions[field.optionsKey]" :key="option" :label="option" :value="option" />
          </el-select>
          <el-input v-else v-model.trim="form[field.key]" :placeholder="field.placeholder" clearable
            :maxlength="field.price ? 11 : 100" />
        </label>
        <label>
          <span>排序</span>
          <el-select v-model="form.sort" @change="search">
            <el-option v-for="option in sortOptions" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
        </label>
      </form>

      <el-alert v-if="optionsError" :title="optionsError" type="warning" :closable="false" show-icon>
        <el-button size="small" @click="loadFilterOptions">重新加载选项</el-button>
      </el-alert>
      <el-alert v-if="inputError" :title="inputError" type="error" :closable="false" show-icon />
    </section>

    <section v-loading="loading" class="result-panel">
      <el-alert v-if="requestError" type="error" :closable="false" show-icon>
        <span>{{ requestError }}　<el-button size="small" @click="load">重试</el-button></span>
      </el-alert>
      <el-empty v-else-if="!loading && !inputError && !list.length" description="没有符合条件的可预订花束。" />
      <ul v-if="list.length" class="results">
        <li v-for="flower in list" :key="flower.id">
          <router-link class="card result-card" :to="{ name: 'flower-detail', params: { id: flower.id }, query: route.query }">
            <img v-if="flower.image" :src="flower.image" alt="" loading="lazy">
            <div v-else class="no-image">暂无图片</div>
            <div class="card-info">
              <strong>{{ flower.name }}</strong>
              <span class="price">¥{{ Number(flower.price).toFixed(2) }} / 束</span>
              <span class="stock">剩余 {{ flower.stock }} 束</span>
            </div>
          </router-link>
        </li>
      </ul>
      <el-pagination v-if="total > 10" background layout="prev, pager, next" class="pager"
        :current-page="page" :page-size="10" :total="total"
        @current-change="next => navigate({ ...route.query, page: next })" />
    </section>
  </div>
</template>

<style scoped>
.storefront {
  max-width: 1120px;
  margin: 0 auto;
  width: 100%;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.toolbar h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.count {
  font-size: 13px;
  font-weight: 400;
  color: #909399;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.filters {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(168px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
  align-items: end;
}

label {
  display: grid;
  gap: 6px;
  font-size: 14px;
  color: #606266;
  min-width: 0;
}

label :deep(.el-select),
label :deep(.el-input) {
  width: 100%;
}

.result-panel {
  min-height: 120px;
}

.results {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
  padding: 0;
  margin: 12px 0;
  list-style: none;
}

.result-card {
  display: block;
  padding: 0;
  overflow: hidden;
  color: inherit;
  transition: box-shadow 0.2s;
}

.result-card:hover,
.result-card:focus-visible {
  box-shadow: 0 4px 16px rgba(25, 103, 227, 0.25);
  outline: none;
}

.result-card img,
.no-image {
  display: block;
  width: 100%;
  height: 160px;
  object-fit: cover;
}

.no-image {
  display: grid;
  place-items: center;
  background: var(--el-color-primary-light-9, #e0edfd);
  color: var(--el-text-color-secondary, #909399);
}

.card-info {
  display: grid;
  gap: 6px;
  padding: 12px;
  font-size: 14px;
}

.price {
  color: var(--el-color-primary, #1967e3);
  font-weight: 600;
}

.stock {
  color: #909399;
}

.pager {
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
