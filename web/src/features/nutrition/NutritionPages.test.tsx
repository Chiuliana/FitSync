import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { addDays } from '../../shared/dates'
import { clientDay, NO_TARGET, TODAY, URL } from '../../test/clientDay'
import { renderApp } from '../../test/renderApp'

const DAY_URL = `GET /api/v1/nutrition/days/${TODAY}`
const SALMON = { id: 'salmon', name: 'Atlantic salmon, raw', kcal: 208, proteinG: 20, carbsG: 0, fatG: 13 }
const SAUCE = { id: 'r2', name: 'Teriyaki sauce', weightG: 80, total: { kcal: 120, proteinG: 4, carbsG: 24, fatG: 0 },
  per100g: { kcal: 150, proteinG: 5, carbsG: 30, fatG: 0 },
  items: [{ kind: 'FOOD', foodId: 'soy', recipeId: null, name: 'Soy sauce', grams: 40, macros: { kcal: 22, proteinG: 3, carbsG: 2, fatG: 0 } }] }
const meal = (id: string, mealType: string, name: string, grams: number | null, kcal: number, source = 'FOOD') =>
  ({ id, mealType, source, foodId: null, recipeId: null, name, grams, macros: { kcal, proteinG: 10, carbsG: 20, fatG: 5 } })
const DAY = {
  date: TODAY,
  total: { kcal: 1240, proteinG: 95, carbsG: 150, fatG: 40 },
  meals: [meal('m1', 'BREAKFAST', 'Rolled oats', 80, 300), meal('m2', 'BREAKFAST', 'Banana', 120, 107),
    meal('m3', 'LUNCH', 'Chicken rice bowl', 400, 833, 'RECIPE')],
  waterMl: 1000,
  target: { kcal: 2000, proteinG: 150, carbsG: 200, fatG: 60, waterMl: 2500, remainingKcal: 760, remainingWaterMl: 1500 },
}

const day = (overrides = {}) => clientDay({
  [DAY_URL]: () => ({ status: 200, body: DAY }),
  [URL.target]: () => ({ status: 200, body: { goal: 'CUT', formula: 'MIFFLIN_ST_JEOR', kcal: 2000, proteinG: 150,
    carbsG: 200, fatG: 60, waterMl: 2500 } }),
  'GET /api/v1/foods?query=sa': () => ({ status: 200, body: [SALMON] }),
  'GET /api/v1/recipes': () => ({ status: 200, body: [SAUCE] }),
  'GET /api/v1/recipes/r2': () => ({ status: 200, body: SAUCE }),
  ...overrides,
})

describe('the nutrition day', () => {
  it('shows the calories against the target, the macros, water and the meals', async () => {
    const { requests } = renderApp('/nutrition', day({ 'POST /api/v1/water': () => ({ status: 201, body: {} }) }))

    const calories = await screen.findByRole('region', { name: 'Calories' })
    expect(await within(calories).findByText('Cut · Mifflin–St Jeor')).toBeInTheDocument()
    expect(calories).toHaveTextContent('Target 2,000 kcal')
    expect(calories).toHaveTextContent('1,240kcal eaten · 760 left')
    expect(calories).toHaveTextContent('Protein95 / 150 g')
    expect(screen.getByRole('region', { name: 'Water' })).toHaveTextContent('1 L / 2.5 L water')
    const breakfast = screen.getByRole('region', { name: 'Breakfast' })
    expect(breakfast).toHaveTextContent('2 items407 kcal')
    expect(within(breakfast).getByText('Rolled oats')).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Lunch' })).toHaveTextContent('Chicken rice bowl · recipe')
    expect(screen.getByRole('link', { name: 'Add to dinner' })).toHaveAttribute('href', `/nutrition/add?meal=DINNER&date=${TODAY}`)
    expect(screen.getByRole('link', { name: 'Eat' })).toHaveAttribute('aria-current', 'page')

    await userEvent.click(screen.getByRole('button', { name: '+250 ml' }))
    await waitFor(() => expect(requests.find((request) => request.url === '/api/v1/water')?.body).toEqual({ date: TODAY, ml: 250 }))
  })

  it('opens an earlier day, but no day ahead', async () => {
    const yesterday = addDays(TODAY, -1)
    const { requests } = renderApp('/nutrition', day({
      [`GET /api/v1/nutrition/days/${yesterday}`]: () => ({ status: 200, body: { ...DAY, date: yesterday, meals: [] } }),
    }))

    expect(await screen.findByRole('button', { name: 'Next day' })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: 'Previous day' }))

    expect(await screen.findByRole('link', { name: 'Add to breakfast' })).toHaveAttribute('href', `/nutrition/add?meal=BREAKFAST&date=${yesterday}`)
    expect(requests.some((request) => request.url === `/api/v1/nutrition/days/${yesterday}`)).toBe(true)
  })

  it('asks a client without a target to set one', async () => {
    renderApp('/nutrition', day({ [URL.target]: NO_TARGET, [DAY_URL]: () => ({ status: 200, body: { ...DAY, target: null } }) }))

    expect(await screen.findByRole('link', { name: /Set your calorie target/ })).toHaveAttribute('href', '/onboarding')
  })
})

describe('adding food', () => {
  it('searches foods and recipes, picks a portion and adds it to the meal', async () => {
    const { requests, router } = renderApp(`/nutrition/add?meal=DINNER&date=${TODAY}`, day({
      'POST /api/v1/meals': () => ({ status: 201, body: {} }),
    }))
    const user = userEvent.setup()

    expect(screen.getByRole('heading', { name: 'Add to dinner' })).toBeInTheDocument()
    await user.type(screen.getByLabelText('Search foods'), 's')
    expect(screen.getByText('Type at least 2 letters to search.')).toBeInTheDocument()
    await user.type(screen.getByLabelText('Search foods'), 'a')

    await user.click(await screen.findByRole('button', { name: /Atlantic salmon, raw/ }))
    const sheet = screen.getByRole('region', { name: 'Portion' })
    await user.click(within(sheet).getByRole('button', { name: 'More' }))
    expect(within(sheet).getByLabelText('Grams')).toHaveTextContent('110')
    expect(within(sheet).getByRole('group', { name: 'Portion' })).toHaveTextContent('229kcal22protein g0carbs g14.3fat g')
    await user.click(within(sheet).getByRole('button', { name: 'Add 110 g' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/nutrition'))
    expect(requests.find((request) => request.url === '/api/v1/meals')?.body).toEqual(
      { date: TODAY, mealType: 'DINNER', foodId: 'salmon', recipeId: null, grams: 110, manual: null })
  })

  it('lists my recipes, and adds food typed in by hand', async () => {
    const { requests } = renderApp(`/nutrition/add?meal=SNACK&date=${TODAY}`, day({
      'POST /api/v1/meals': () => ({ status: 201, body: {} }),
    }))
    const user = userEvent.setup()

    await user.click(screen.getByRole('button', { name: 'My recipes' }))
    expect(await screen.findByRole('button', { name: /Teriyaki sauce/ })).toHaveTextContent('Recipe')

    await user.click(screen.getByRole('button', { name: 'Manual' }))
    await user.type(screen.getByLabelText('Name'), 'Protein bar')
    await user.type(screen.getByLabelText('Calories (kcal)'), '210')
    await user.type(screen.getByLabelText('Protein (g)'), '20')
    await user.click(screen.getByRole('button', { name: 'Add' }))

    await waitFor(() => expect(requests.find((request) => request.url === '/api/v1/meals')?.body).toEqual({ date: TODAY,
      mealType: 'SNACK', foodId: null, recipeId: null, grams: null,
      manual: { name: 'Protein bar', kcal: 210, proteinG: 20, carbsG: 0, fatG: 0 } }))
  })

  it('opens a food’s details and adds it to another meal', async () => {
    const { requests } = renderApp(`/nutrition/add?meal=DINNER&date=${TODAY}`, day({
      'POST /api/v1/meals': () => ({ status: 201, body: {} }),
    }))
    const user = userEvent.setup()

    await user.type(screen.getByLabelText('Search foods'), 'sa')
    await user.click(await screen.findByRole('button', { name: /Atlantic salmon, raw/ }))
    await user.click(screen.getByRole('link', { name: 'Details ›' }))

    expect(await screen.findByRole('heading', { name: 'Atlantic salmon, raw' })).toBeInTheDocument()
    expect(screen.getByText('208 kcal / 100 g')).toBeInTheDocument()
    expect(screen.getByText('Default illustration')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Dinner' })).toHaveAttribute('aria-pressed', 'true')
    await user.click(screen.getByRole('button', { name: 'Lunch' }))
    await user.click(screen.getByRole('button', { name: 'Add 100 g to lunch' }))

    await waitFor(() => expect(requests.find((request) => request.url === '/api/v1/meals')?.body)
      .toMatchObject({ mealType: 'LUNCH', foodId: 'salmon', grams: 100 }))
  })
})

describe('the recipe builder', () => {
  it('builds a recipe of a food and a sub-recipe, with the totals, and saves it', async () => {
    const { requests, router } = renderApp(`/nutrition/recipes/new?meal=DINNER&date=${TODAY}`, day({
      'POST /api/v1/recipes': () => ({ status: 201, body: { ...SAUCE, id: 'r3', name: 'Salmon bowl' } }),
    }))
    const user = userEvent.setup()

    await user.type(screen.getByLabelText('Recipe name'), 'Salmon bowl')
    await user.click(screen.getByRole('button', { name: '+ Food' }))
    await user.type(within(screen.getByRole('region', { name: 'Add a food' })).getByLabelText('Search foods'), 'sa')
    await user.click(await screen.findByRole('button', { name: /Atlantic salmon, raw/ }))
    await user.click(screen.getByRole('button', { name: 'More Atlantic salmon, raw' }))
    await user.click(screen.getByRole('button', { name: '+ Sub-recipe' }))
    await user.click(await screen.findByRole('button', { name: /Teriyaki sauce/ }))

    expect(screen.getByRole('region', { name: 'Totals' })).toHaveTextContent('379kcal27protein g30carbs g14.3fat g')
    expect(screen.getByText('2 ingredients · 210 g total')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Ingredients of Teriyaki sauce' }))
    expect(await screen.findByText('Soy sauce')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Save recipe' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/nutrition/add'))
    expect(requests.find((request) => request.url === '/api/v1/recipes' && request.method === 'POST')?.body).toEqual({
      name: 'Salmon bowl', items: [{ foodId: 'salmon', recipeId: null, grams: 110 }, { foodId: null, recipeId: 'r2', grams: 100 }] })
  })
})
