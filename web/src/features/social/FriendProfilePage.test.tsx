import { screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { DAN, ELENA, renderAsAna } from '../../test/socialBackend'

describe("a friend's profile", () => {
  it('shows what the friend shares, what they keep private, and the ways to compare and challenge', async () => {
    renderAsAna(`/social/friends/${DAN}`, [])

    expect(await screen.findByRole('heading', { name: 'dan' })).toBeInTheDocument()
    const stats = await screen.findByRole('region', { name: 'Last 30 days' })
    expect(stats).toHaveTextContent('2workouts / 30 days')
    expect(stats).toHaveTextContent('7.0 tvolume / 30 days')
    expect(stats).toHaveTextContent('2 / 4active weeks')
    expect(within(screen.getByRole('region', { name: 'Shared with friends' })).getByText('Workout · Today')).toBeInTheDocument()
    const hidden = screen.getByRole('region', { name: 'Not shared' })
    expect(hidden).toHaveTextContent('Weight')
    expect(hidden).toHaveTextContent('Photos · later')
    expect(screen.getByRole('link', { name: 'Compare' })).toHaveAttribute('href', `/social?friend=${DAN}`)
    expect(screen.getByRole('link', { name: 'Challenge dan' })).toHaveAttribute('href', `/challenges/new?friend=${DAN}`)
  })

  it('shows only locks for a friend who shares nothing', async () => {
    renderAsAna(`/social/friends/${ELENA}`, [])

    expect(await screen.findByText('elena shares nothing with friends yet.')).toBeInTheDocument()
    expect(screen.queryByRole('region', { name: 'Last 30 days' })).not.toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Not shared' })).toHaveTextContent('Workouts')
  })

  it('is opened from Social, and Compare comes back to the same friend', async () => {
    renderAsAna(`/social?friend=${ELENA}`, [])

    expect(await screen.findByRole('button', { name: 'Compare with elena' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByRole('link', { name: 'View profile' })).toHaveAttribute('href', `/social/friends/${ELENA}`)
  })
})
