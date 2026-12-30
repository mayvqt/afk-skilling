package com.afkskilling;

import java.util.ArrayList;
import java.util.List;
import javax.inject.Singleton;
import lombok.Value;

/** Private messages that arrived while nobody was at the keyboard, until the next key press or click. */
@Singleton
final class MissedMessages
{
	@Value
	static class Message
	{
		String sender;
		String text;
		long receivedNanos;
	}

	private List<Message> messages = List.of();

	/** Newest first. Each change makes a new list, so callers can compare by identity. */
	synchronized List<Message> list()
	{
		return messages;
	}

	synchronized void add(String sender, String text)
	{
		List<Message> next = new ArrayList<>(messages.size() + 1);
		next.add(new Message(sender, text, System.nanoTime()));
		next.addAll(messages);
		messages = next;
	}

	synchronized void clear()
	{
		messages = List.of();
	}
}
