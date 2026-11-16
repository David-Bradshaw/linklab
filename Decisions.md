**Decision 3: How is the count maintained and what happens if it goes wrong?**

We maintain the daily click count in *LinkClickedConsumer* which receives click events 
from Kafka and calls *DailyClickCounts.record()* separately from the existing click log. 
We use the original timestamp from the event to ensure that delayed clicks are recorded 
under the correct UTC day. We chose to update the count in the consumer rather than 
during the redirect to avoid slowing down the redirect process. If recording fails or 
throws an exception, we log the error but do not automatically retry, 
meaning some clicks may be lost from the daily count. We also pass a consistent 
click ID so that duplicate events can be detected.

Personal Explanation: Ivan 
Writer

modified LinkClickedConsumer to update daily click counts whenever a click event is received 
from Kafka. The consumer continues to record clicks through the existing ClickEventService, 
while separately calling DailyClickCounts.record() to update the daily counter. 
I used the original timestamp from the click event rather than the processing time to 
ensure that delayed events are assigned to the correct UTC day. I also added handling for 
successful, duplicate and failed recordings, logging any errors without automatically retrying 
failed updates. Finally, I added the DailyClickCounts placeholder interface, which allows the Writer to 
theoretically communicate with the Store implementation.

