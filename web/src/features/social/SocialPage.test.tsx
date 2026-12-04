import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { challenge, DAN, participant, renderAsAna } from '../../test/socialBackend'

describe('Social', () => {
  it('compares the client with the first friend, week by week, and offers a challenge', async () => {
    renderAsAna('/social', [])

    expect(await screen.findByRole('heading', { name: 'Friends' })).toBeInTheDocument()
    expect(await screen.findByRole('button', { name: 'Add friend, 1 pending request' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Compare with dan' })).toHaveAttribute('aria-pressed', 'true')

    const compare = await screen.findByRole('region', { name: 'Compare with dan' })
    expect(await within(compare).findByText('5.0 t')).toBeInTheDocument()                 // Ana: 3 t + 2 t
    expect(within(compare).getByText('7.0 t')).toBeInTheDocument()                        // Dan: 3 t + 4 t
    expect(within(compare).getByText('dan leads')).toBeInTheDocument()

    await userEvent.click(within(compare).getByRole('button', { name: 'Consistency' }))
    expect(within(compare).getByText('You lead')).toBeInTheDocument()                     // 2 days each: a tie
    expect(within(compare).getByRole('img')).toHaveAccessibleName('Last four weeks of consistency: you 2, dan 2')
    await userEvent.click(within(compare).getByRole('button', { name: 'PRs' }))           // FR-21
    expect(within(compare).getByRole('img')).toHaveAccessibleName('Last four weeks of prs: you 0, dan 3')

    expect(screen.getByRole('link', { name: 'Challenge dan' })).toHaveAttribute('href', `/challenges/new?friend=${DAN}`)
    expect(screen.getByRole('link', { name: 'Social' })).toHaveAttribute('aria-current', 'page')
  })

  it('says when a friend keeps workouts private', async () => {
    renderAsAna('/social', [])

    await userEvent.click(await screen.findByRole('button', { name: 'Compare with elena' }))

    expect(await screen.findByText('elena keeps workouts private')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Challenge elena' })).toBeInTheDocument()
  })

  it('sends a friend request by email and accepts one received', async () => {
    const { requests } = renderAsAna('/social', [], {
      'POST /api/v1/friends': () => ({ status: 201, body: {} }),
      'PUT /api/v1/friends/f3': () => ({ status: 200, body: {} }),
    })
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: /^Add friend/ }))
    const panel = screen.getByRole('region', { name: 'Add friends' })
    await user.type(within(panel).getByLabelText('Friend’s email'), 'maria@example.com')
    await user.click(within(panel).getByRole('button', { name: 'Send' }))
    expect(await within(panel).findByText('Request sent.')).toBeInTheDocument()

    expect(within(panel).getByText('radu@example.com')).toBeInTheDocument()
    await user.click(within(panel).getByRole('button', { name: 'Accept' }))

    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({ email: 'maria@example.com' })
    expect(requests.find((request) => request.method === 'PUT')?.body).toEqual({ answer: 'ACCEPT' })
  })

  it('lists the challenges with the client’s place, progress or invitation, without the cancelled ones', async () => {
    renderAsAna('/social', [
      challenge(),
      challenge({ id: 'ch2', workouts: 8, days: 14, status: 'INVITING', creatorId: DAN, participants: [
        participant(DAN, 'dan@example.com'), participant('11111111-1111-1111-1111-111111111111', 'ana@example.com',
          { status: 'INVITED' }),
      ] }),
      challenge({ id: 'ch3', workouts: 5, days: 7, status: 'CANCELLED' }),
    ])

    const list = await screen.findByRole('region', { name: 'Challenges' })
    const active = within(list).getByRole('link', { name: /12 workouts in 30 days/ })
    expect(active).toHaveTextContent('#2')                                                // Dan has 8, Ana 7
    expect(active).toHaveTextContent('7/12')
    expect(active).toHaveAttribute('href', '/challenges/ch1')
    expect(within(list).getByRole('link', { name: /8 workouts in 14 days/ })).toHaveTextContent('Invited · tap to join')
    expect(within(list).queryByText(/5 workouts in 7 days/)).not.toBeInTheDocument()
  })
})
